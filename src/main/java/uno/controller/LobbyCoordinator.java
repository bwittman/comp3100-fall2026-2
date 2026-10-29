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
        if (message instanceof PlayerAction) {
            PlayerAction action = (PlayerAction) message;

            if (action.getType() == ActionType.JOIN_LOBBY) {
                handleJoinRequest(clientId, action);
            } else {
                sendError(clientId, "Unsupported lobby action.");
            }
        } else {
            sendError(clientId, "Invalid message format.");
        }
    }

    /**
     * Validates a join request and accepts or rejects the player.
     *
     * @param clientId the ID of the requesting client
     * @param request the player's join request
     */
    private synchronized void handleJoinRequest(int clientId, PlayerAction request) {
        if (gameStarted) {
            sendJoinRejected(clientId, "The game has already started.");
        } else {
            String name = request.getPlayerName();

            if (name == null || name.trim().isEmpty()) {
                sendJoinRejected(clientId, "Please enter a valid player name.");
            } else {
                if (lobbyManager.isFull()) {
                    sendJoinRejected(clientId, "The lobby is full.");
                } else if (lobbyManager.isNameTaken(name)) {
                    sendJoinRejected(clientId, "That name is already in use. Please choose a different name.");
                } else {
                    boolean added = lobbyManager.addHuman(name, clientId);

                    if (!added) {
                        sendJoinRejected(clientId, "Could not join the lobby. Please try again.");
                    } else {
                        try {
                            hostServer.sendToClient(
                                    clientId,
                                    new NetworkResponse(
                                            NetworkResponse.ResponseType.JOIN_ACCEPTED,
                                            "You joined the lobby.",
                                            null,
                                            null
                                    )
                            );
                        } catch (IOException exception) {
                            lobbyManager.removeHuman(clientId);
                            System.out.println("Could not confirm join for client " + clientId + ": " + exception.getMessage());
                        }

                        broadcastLobbyUpdate();
                    }
                }
            }
        }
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

        NetworkResponse update = new NetworkResponse(
                NetworkResponse.ResponseType.LOBBY_UPDATE,
                "Players: " + names.size() + "/" + lobbyManager.getMaxPlayers(),
                null,
                names
        );

        hostServer.broadcast(update);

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
        sendMessage(clientId, new NetworkResponse(
                NetworkResponse.ResponseType.JOIN_REJECTED,
                reason,
                null,
                null
        ));
    }

    /**
     * Sends an error response to a client.
     *
     * @param clientId the ID of the client to notify
     * @param reason the error description
     */
    private void sendError(int clientId, String reason) {
        sendMessage(clientId, new NetworkResponse(
                NetworkResponse.ResponseType.ERROR,
                reason,
                null,
                null
        ));
    }

    /**
     * Sends a message to one connected client and logs delivery failures.
     *
     * @param clientId the ID of the receiving client
     * @param message the message to send
     */
    private void sendMessage(int clientId, NetworkResponse message) {
        try {
            hostServer.sendToClient(clientId, message);
        } catch (IOException exception) {
            System.out.println("Could not send message to client " + clientId + ": " + exception.getMessage());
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
        } else {
            if (!lobbyManager.canStart()) {
                throw new IllegalStateException("At least two players are required to start the game.");
            } else {
                gameStarted = true;

                hostServer.broadcast(new NetworkResponse(
                        NetworkResponse.ResponseType.START_GAME,
                        "The host has started the game.",
                        null,
                        null
                ));
            }
        }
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