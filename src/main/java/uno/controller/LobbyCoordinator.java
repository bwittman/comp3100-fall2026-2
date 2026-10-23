
package uno.controller;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Coordinates lobby activity between the host server and lobby manager.
 * It processes join requests, tracks disconnected players, and broadcasts
 * lobby updates to connected clients.
 */
public class LobbyCoordinator {

    private final HostServer hostServer;
    private final LobbyManager lobbyManager;
    private LobbyController lobbyController;
    private boolean gameStarted;

    /**
     * Creates a lobby coordinator and registers its callbacks with the server.
     *
     * @param hostServer the server accepting player connections
     * @param lobbyManager the manager tracking lobby participants
     */
    public LobbyCoordinator(
            HostServer hostServer,
            LobbyManager lobbyManager) {

        this.hostServer = hostServer;
        this.lobbyManager = lobbyManager;

        hostServer.setMessageHandler(this::handleMessage);
        hostServer.setDisconnectHandler(this::handleDisconnect);
    }
    /**
     * Registers the controller responsible for refreshing the host's lobby UI.
     *
     * @param lobbyController the controller that displays lobby participants
     */
    public void setLobbyController(LobbyController lobbyController) {
        this.lobbyController = lobbyController;
    }
    /**
     * Processes a message received from a connected client.
     *
     * @param clientId the ID of the client sending the message
     * @param message the message received from the client
     */
    private synchronized void handleMessage(int clientId, Object message) {
        if (!(message instanceof NetworkMessage networkMessage)) {
            sendError(clientId, "Invalid message.");
            return;
        }

        switch (networkMessage.getType()) {
            case JOIN_REQUEST ->
                    handleJoinRequest(clientId, networkMessage);

            default ->
                    sendError(clientId, "Unsupported lobby message.");
        }
    }

    /**
     * Validates a join request and accepts or rejects the player.
     *
     * @param clientId the ID of the requesting client
     * @param request the player's join request
     */
    private synchronized void handleJoinRequest(
            int clientId,
            NetworkMessage request) {

        if (gameStarted) {
            sendJoinRejected(clientId, "The game has already started.");
            return;
        }

        String name = request.getPlayerName();

        if (name == null || name.trim().isEmpty()) {
            sendJoinRejected(clientId, "Please enter a valid player name.");
            return;
        }

        if (lobbyManager.isFull()) {
            sendJoinRejected(clientId, "The lobby is full.");
            return;
        }

        boolean added = lobbyManager.addHuman(name, clientId);

        if (!added) {
            sendJoinRejected(
                    clientId,
                    "That name is already in use or the lobby is full.");
            return;
        }

        try {
            hostServer.sendToClient(
                    clientId,
                    new NetworkMessage(
                            NetworkMessage.Type.JOIN_ACCEPTED,
                            name.trim(),
                            "You joined the lobby."
                    )
            );
        } catch (IOException exception) {
            lobbyManager.removeHuman(clientId);
            System.out.println(
                    "Could not confirm join for client "
                            + clientId + ": " + exception.getMessage());
            return;
        }

        broadcastLobbyUpdate();
    }

    /**
     * Removes a disconnected human player and updates the remaining clients.
     *
     * @param clientId the ID of the disconnected client
     */
    private synchronized void handleDisconnect(int clientId) {
        if (lobbyManager.removeHuman(clientId)) {
            broadcastLobbyUpdate();
        }
    }

    /**
     * Sends the current participant names and available capacity to clients.
     */
    public synchronized void broadcastLobbyUpdate() {
        List<String> names = lobbyManager.getPlayers()
                .stream()
                .map(LobbyPlayer::getName)
                .collect(Collectors.toList());

        NetworkMessage update = new NetworkMessage(
                NetworkMessage.Type.LOBBY_UPDATE,
                null,
                lobbyManager.getAvailableSlots() + " slots available",
                names
        );

        hostServer.broadcast(update);
        // Refresh the host's UI on the JavaFX Application Thread.
        if (lobbyController != null) {
            lobbyController.refreshLobbyFromNetwork();
        }
    }

    /**
     * Sends a join-rejection response to a client.
     *
     * @param clientId the ID of the client to notify
     * @param reason the reason the request was rejected
     */
    private void sendJoinRejected(int clientId, String reason) {
        sendMessage(clientId, new NetworkMessage(
                NetworkMessage.Type.JOIN_REJECTED,
                null,
                reason
        ));
    }

    /**
     * Sends an error response to a client.
     *
     * @param clientId the ID of the client to notify
     * @param reason the error description
     */
    private void sendError(int clientId, String reason) {
        sendMessage(clientId, new NetworkMessage(
                NetworkMessage.Type.ERROR,
                null,
                reason
        ));
    }

    /**
     * Sends a message to one connected client and logs delivery failures.
     *
     * @param clientId the ID of the receiving client
     * @param message the message to send
     */
    private void sendMessage(int clientId, NetworkMessage message) {
        try {
            hostServer.sendToClient(clientId, message);
        } catch (IOException exception) {
            System.out.println(
                    "Could not send message to client "
                            + clientId + ": " + exception.getMessage());
        }
    }

    /**
     * Starts the game and notifies every connected client.
     *
     * @throws IllegalStateException if the game has already started
     *         or the lobby does not have enough players
     */
    public synchronized void markGameStarted() {
        if (gameStarted) {
            throw new IllegalStateException("The game has already started.");
        }

        if (!lobbyManager.canStart()) {
            throw new IllegalStateException(
                    "At least two players are required to start the game.");
        }

        // Prevent additional players from joining the lobby.
        gameStarted = true;

        // Tell every connected client to transition to the game screen.
        hostServer.broadcast(new NetworkMessage(
                NetworkMessage.Type.START_GAME,
                null,
                "The host has started the game."
        ));
    }

    /**
     * Removes a human player from the lobby and disconnects their socket.
     *
     * @param clientId the ID of the player being kicked
     * @throws java.io.IOException if the player cannot be disconnected
     */
    public void kickPlayer(int clientId) throws java.io.IOException {
        boolean playerExists = false;

        for (LobbyPlayer player : lobbyManager.getPlayers()) {
            if (player.getType() == LobbyPlayer.PlayerType.HUMAN
                    && player.getClientId() == clientId) {
                playerExists = true;
                break;
            }
        }

        if (!playerExists) {
            throw new java.io.IOException(
                    "The selected human player is no longer in the lobby.");
        }

        // Remove the player from the lobby's authoritative player list.
        lobbyManager.removeHuman(clientId);

        try {
            // Closing the socket causes HostServer to clean up the connection.
            hostServer.disconnectClient(clientId);
        } finally {
            // Keep the host and remaining clients in sync.
            broadcastLobbyUpdate();
        }
    }

}
