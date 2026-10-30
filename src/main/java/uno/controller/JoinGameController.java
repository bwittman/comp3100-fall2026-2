package uno.controller;

import javafx.application.Platform;
import javafx.stage.Stage;
import uno.view.ClientLobbyView;
import uno.view.JoinGameView;
import uno.view.MainMenuView;

import java.io.IOException;

public class JoinGameController {

    private final JoinGameView view;
    private final Stage stage;

    public JoinGameController(JoinGameView view, Stage stage) {
        this.view = view;
        this.stage = stage;

        view.getConnectButton().setOnAction(event -> connect());
        view.getBackButton().setOnAction(event -> goBack());
    }

    private void connect() {
        String name = view.getNameField().getText().trim();
        String host = view.getIpField().getText().trim();

        if (name.isEmpty() || host.isEmpty()) {
            view.getStatusLabel().setText(
                    "Enter your name and host IP address.");
        } else {
            view.getConnectButton().setDisable(true);
            view.getStatusLabel().setText("Connecting to host...");

            Thread connectThread = new Thread(() -> {
                ClientConnection connection = null;

                try {
                    connection = new ClientConnection(
                            host,
                            NetworkConfig.STANDARD_PORT
                    );

                    connection.send(PlayerAction.joinLobby(name));

                    Object responseObj = connection.receive();

                    if (responseObj instanceof NetworkResponse) {
                        NetworkResponse response =
                                (NetworkResponse) responseObj;

                        if (response.getType()
                                == NetworkResponse.ResponseType.JOIN_REJECTED) {
                            String reason = response.getMessage();
                            connection.close();

                            Platform.runLater(() -> {
                                if (reason == null) {
                                    view.getStatusLabel().setText(
                                            "The host rejected your request.");
                                } else {
                                    view.getStatusLabel().setText(reason);
                                }

                                view.getConnectButton().setDisable(false);
                            });

                        } else if (response.getType()
                                == NetworkResponse.ResponseType.JOIN_ACCEPTED) {
                            ClientConnection acceptedConnection = connection;

                            Platform.runLater(() -> {
                                ClientLobbyView lobbyView =
                                        new ClientLobbyView();

                                // Pass the accepted name so the lobby
                                // can identify this player's row.
                                new ClientLobbyController(
                                        lobbyView,
                                        stage,
                                        acceptedConnection,
                                        name
                                );

                                stage.getScene().setRoot(lobbyView.getRoot());
                            });

                        } else {
                            throw new IOException(
                                    "Unexpected response from the host.");
                        }
                    } else {
                        throw new IOException(
                                "Invalid message type received during join.");
                    }

                } catch (IOException | ClassNotFoundException exception) {
                    if (connection != null) {
                        try {
                            connection.close();
                        } catch (IOException ignored) {
                            // The connection may already be closed.
                        }
                    }

                    Platform.runLater(() -> {
                        view.getStatusLabel().setText(
                                "Connection failed: "
                                        + exception.getMessage());
                        view.getConnectButton().setDisable(false);
                    });
                }
            }, "UNO-Connect-Thread");

            connectThread.setDaemon(true);
            connectThread.start();
        }
    }

    private void goBack() {
        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        stage.getScene().setRoot(mainMenuView.getRoot());
    }
}