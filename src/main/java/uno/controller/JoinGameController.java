
package uno.controller;

import javafx.application.Platform;
import javafx.scene.control.Alert;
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
        String portText = view.getPortField().getText().trim();

        if (name.isEmpty() || host.isEmpty() || portText.isEmpty()) {
            view.getStatusLabel().setText(
                    "Enter your name, host IP, and port.");
            return;
        }

        final int port;

        try {
            port = Integer.parseInt(portText);

            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException exception) {
            view.getStatusLabel().setText(
                    "Enter a valid port from 1 to 65535.");
            return;
        }

        view.getConnectButton().setDisable(true);
        view.getStatusLabel().setText("Connecting to host...");

        Thread connectThread = new Thread(() -> {
            ClientConnection connection = null;

            try {
                connection = new ClientConnection(host, port);

                connection.send(new NetworkMessage(
                        NetworkMessage.Type.JOIN_REQUEST,
                        name,
                        null));

                NetworkMessage response = connection.receive();

                if (response.getType()
                        == NetworkMessage.Type.JOIN_REJECTED) {
                    String reason = response.getDetails();
                    connection.close();

                    Platform.runLater(() -> {
                        view.getStatusLabel().setText(
                                reason == null
                                        ? "The host rejected your request."
                                        : reason);
                        view.getConnectButton().setDisable(false);
                    });
                    return;
                }

                if (response.getType()
                        != NetworkMessage.Type.JOIN_ACCEPTED) {
                    throw new IOException(
                            "Unexpected response from the host.");
                }

                ClientConnection acceptedConnection = connection;

                Platform.runLater(() -> {
                    ClientLobbyView lobbyView = new ClientLobbyView();

                    new ClientLobbyController(
                            lobbyView, stage, acceptedConnection);

                    stage.getScene().setRoot(lobbyView.getRoot());
                });

            } catch (IOException | ClassNotFoundException exception) {
                if (connection != null) {
                    try {
                        connection.close();
                    } catch (IOException ignored) {
                    }
                }

                Platform.runLater(() -> {
                    view.getStatusLabel().setText(
                            "Connection failed: " + exception.getMessage());
                    view.getConnectButton().setDisable(false);
                });
            }
        }, "UNO-Connect-Thread");

        connectThread.setDaemon(true);
        connectThread.start();
    }

    private void goBack() {
        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        stage.getScene().setRoot(mainMenuView.getRoot());
    }
}
