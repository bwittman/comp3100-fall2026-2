package uno.controller;

import javafx.application.Platform;
import javafx.stage.Stage;
import uno.view.ClientLobbyView;
import uno.view.JoinGameView;
import uno.view.MainMenuView;

import java.io.IOException;

/** Controls the Join Game screen: connects to the host and joins its lobby. */
public class JoinGameController {

    private final JoinGameView view;
    private final Stage stage;

    private volatile boolean cancelled;
    private volatile ClientConnection pendingConnection;

    public JoinGameController(JoinGameView view, Stage stage) {
        this.view = view;
        this.stage = stage;

        view.getConnectButton().setOnAction(event -> connect());
        view.getBackButton().setOnAction(event -> goBack());
    }

    /**
     * Checks the inputs, then connects on a background thread
     * so the window stays responsive.
     */
    private void connect() {
        String name = view.getNameField().getText().trim();
        String host = view.getIpField().getText().trim();

        if (name.isEmpty() || host.isEmpty()) {
            view.getStatusLabel().setText(
                    "Enter your name and host IP address.");
            return;
        }

        view.getConnectButton().setDisable(true);
        view.getStatusLabel().setText("Connecting to host...");

        Thread connectThread = new Thread(
                () -> attemptConnection(name, host),
                "UNO-Connect-Thread"
        );

        connectThread.setDaemon(true);
        connectThread.start();
    }

    /**
     * Runs on the connect thread: opens the socket, asks to join, and opens
     * the client lobby if the host accepts. The player can press Back at
     * any time, so canceled is checked after each slow step.
     */
    private void attemptConnection(String name, String host) {
        ClientConnection connection = null;

        try {
            if (cancelled) {
                return;
            }

            connection = new ClientConnection(
                    host,
                    NetworkConfig.STANDARD_PORT
            );

            pendingConnection = connection;

            // Cancel may have been clicked while connecting.
            if (cancelled) {
                closeQuietly(connection);
                pendingConnection = null;
                return;
            }

            connection.send(PlayerAction.joinLobby(name));

            Object responseObject = connection.receive();

            if (!(responseObject instanceof NetworkResponse response)) {
                throw new IOException(
                        "Invalid message type received during join.");
            }

            if (response.getType()
                    == NetworkResponse.ResponseType.JOIN_REJECTED) {

                closeQuietly(connection);
                pendingConnection = null;

                String reason = response.getMessage();

                showConnectionFailure(
                        reason == null || reason.isBlank()
                                ? "The host rejected your request."
                                : reason
                );

            } else if (response.getType()
                    == NetworkResponse.ResponseType.JOIN_ACCEPTED) {

                ClientConnection acceptedConnection = connection;

                Platform.runLater(() -> {
                    // Check again because Cancel may have been clicked
                    // after the host accepted but before this callback.
                    if (cancelled) {
                        closeQuietly(acceptedConnection);
                        pendingConnection = null;
                        return;
                    }

                    ClientLobbyView lobbyView = new ClientLobbyView();

                    new ClientLobbyController(
                            lobbyView,
                            stage,
                            acceptedConnection,
                            name
                    );

                    pendingConnection = null;
                    stage.getScene().setRoot(lobbyView.getRoot());
                });

            } else {
                throw new IOException(
                        "Unexpected response from the host.");
            }

        } catch (IOException | ClassNotFoundException exception) {
            closeQuietly(connection);
            pendingConnection = null;

            String detail = exception.getMessage();

            showConnectionFailure(
                    detail == null || detail.isBlank()
                            ? "Connection failed. Check the host address "
                            + "and try again."
                            : "Connection failed: " + detail
            );
        }
    }

    /** Shows the error and re-enables Connect, unless the player already left. */
    private void showConnectionFailure(String message) {
        Platform.runLater(() -> {
            if (!cancelled) {
                view.getStatusLabel().setText(message);
                view.getConnectButton().setDisable(false);
            }
        });
    }

    /** Back button: cancels any connection in progress and returns to the menu. */
    private void goBack() {
        cancelled = true;

        ClientConnection connection = pendingConnection;
        pendingConnection = null;
        closeQuietly(connection);

        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        stage.getScene().setRoot(mainMenuView.getRoot());
    }

    /** Closes a connection that may be null or already closed. */
    private void closeQuietly(ClientConnection connection) {
        if (connection != null) {
            try {
                connection.close();
            } catch (IOException ignored) {
                // The connection may already be closed.
            }
        }
    }
}
