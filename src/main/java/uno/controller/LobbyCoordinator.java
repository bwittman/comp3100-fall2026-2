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
     */
    public void setLobbyController(LobbyController lobbyController) {
        this.lobbyController = lobbyController;
    }

    /**
     * Processes a message received from a connected client.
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
     */
    private synchronized void handleJoinRequest(
            int clientId, PlayerAction request) {

        if (gameStarted) {
            sendJoinRejected(clientId, "The game has already started.");
        } else {
            String name = request.getPlayerName();

            if (name == null || name.trim().isEmpty()) {
                sendJoinRejected(
                        clientId, "Please enter a valid player name.");
            } else {
                if (lobbyManager.isFull()) {
                    sendJoinRejected(clientId, "The lobby is full.");
                } else if (lobbyManager.isNameTaken(name)) {
                    sendJoinRejected(
                            clientId,
                            "That name is already in use. Please choose a different name."
                    );
                } else {
                    boolean added = lobbyManager.addHuman(name, clientId);

                    if (!added) {
                        sendJoinRejected(
                                clientId,
                                "Could not join the lobby. Please try again."
                        );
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
                            System.out.println(
                                    "Could not confirm join for client "
                                            + clientId + ": "
                                            + exception.getMessage());
                        }

                        broadcastLobbyUpdate();
                    }
                }
            }
        }
    }

    /**
     * Removes a disconnected human player and updates the remaining clients.
     */
    private synchronized void handleDisconnect(int clientId) {
        if (lobbyManager.removeHuman(clientId)) {
            broadcastLobbyUpdate();
        }
    }

    /**
     * Sends player names, types, and available capacity to clients.
     */
    public synchronized void broadcastLobbyUpdate() {
        List<LobbyPlayer> players =
                new java.util.ArrayList<>(lobbyManager.getPlayers());

        List<String> names = players.stream()
                .map(LobbyPlayer::getName)
                .collect(Collectors.toList());

        List<String> types = players.stream()
                .map(player -> switch (player.getType()) {
                    case HOST -> "Host";
                    case AI -> "AI";
                    case HUMAN -> "Human";
                })
                .collect(Collectors.toList());

        NetworkResponse update = new NetworkResponse(
                NetworkResponse.ResponseType.LOBBY_UPDATE,
                "Players: " + names.size() + "/"
                        + lobbyManager.getMaxPlayers(),
                null,
                names,
                types
        );

        hostServer.broadcast(update);

        if (lobbyController != null) {
            lobbyController.refreshLobbyFromNetwork();
        }
    }
    /**
     * Restores the lobby after a finished match while keeping connections open.
     */
    public void resumeLobby() {
        // Match the lock order used by the server's callbacks.
        synchronized (hostServer) {
            synchronized (this) {
                gameStarted = false;

                hostServer.setMessageHandler(this::handleMessage);
                hostServer.setDisconnectHandler(this::handleDisconnect);

                // Use a snapshot because removing players changes the roster.
                List<LobbyPlayer> players =
                        new java.util.ArrayList<>(lobbyManager.getPlayers());

                for (LobbyPlayer player : players) {
                    if (player.getType() == LobbyPlayer.PlayerType.HUMAN
                            && !hostServer.isClientConnected(
                            player.getClientId())) {
                        lobbyManager.removeHuman(player.getClientId());
                    }
                }

                hostServer.broadcast(new NetworkResponse(
                        NetworkResponse.ResponseType.RETURN_TO_LOBBY,
                        "The host has returned to the lobby.",
                        null,
                        null
                ));

                broadcastLobbyUpdate();
            }
        }
    }

    /**
     * Sends a join-rejection response to a client.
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
     */
    private void sendMessage(int clientId, NetworkResponse message) {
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
            throw new IllegalStateException(
                    "The game has already started.");
        } else {
            if (!lobbyManager.canStart()) {
                throw new IllegalStateException(
                        "At least two players are required to start the game.");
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
     * @throws IOException if the player cannot be disconnected
     */
    public void kickPlayer(int clientId) throws IOException {
        boolean playerExists = false;

        for (LobbyPlayer player : lobbyManager.getPlayers()) {
            if (player.getType() == LobbyPlayer.PlayerType.HUMAN
                    && player.getClientId() == clientId) {
                playerExists = true;
                break;
            }
        }

        if (!playerExists) {
            throw new IOException(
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