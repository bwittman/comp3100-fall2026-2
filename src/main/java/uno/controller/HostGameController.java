
package uno.controller;

import java.io.IOException;

import javafx.scene.control.Alert;
import javafx.stage.Stage;
import uno.view.HostGameView;
import uno.view.LobbyView;
import uno.view.MainMenuView;

/**
 * Controls the host setup screen and initializes a multiplayer lobby.
 */
public class HostGameController {

    private final HostGameView view;
    private final Stage stage;

    private HostServer hostServer;
    private LobbyManager lobbyManager;
    private LobbyCoordinator lobbyCoordinator;

    /**
     * Creates the controller and connects the setup screen's buttons.
     *
     * @param view the host setup screen
     * @param stage the main application window
     */
    public HostGameController(HostGameView view, Stage stage) {
        this.view = view;
        this.stage = stage;
        setupButtonActions();
    }

    /**
     * Connects the Create and Cancel buttons to their actions.
     */
    private void setupButtonActions() {
        view.getCreateButton().setOnAction(event -> createGame());
        view.getCancelButton().setOnAction(event -> goBack());
    }

    /**
     * Validates the host's settings, starts the server, creates the lobby,
     * and opens the lobby screen.
     */
    private void createGame() {
        String playerName = view.getPlayerNameField().getText().trim();
        String portText = view.getPortField().getText().trim();
        String maxPlayersText = view.getMaxPlayersField().getText().trim();

        if (playerName.isEmpty()) {
            showError("Please enter your player name.");
            return;
        }

        int port;
        int maxPlayers;

        // Convert the text inputs to numbers and handle invalid values.
        try {
            port = Integer.parseInt(portText);
            maxPlayers = Integer.parseInt(maxPlayersText);
        } catch (NumberFormatException exception) {
            showError("Port and Max Players must be whole numbers.");
            return;
        }

        if (port < 1 || port > 65535) {
            showError("Port must be between 1 and 65535.");
            return;
        }

        if (maxPlayers < 2 || maxPlayers > 6) {
            showError("Max Players must be between 2 and 6.");
            return;
        }

        hostServer = new HostServer(maxPlayers);

        try {
            // Start listening for incoming player connections.
            hostServer.start(port);

            // The host occupies the first slot in the lobby.
            lobbyManager = new LobbyManager(maxPlayers, playerName);

            // Connect incoming network messages to the lobby logic.
            lobbyCoordinator = new LobbyCoordinator(
                    hostServer,
                    lobbyManager
            );

            String hostIP;

            try {
                hostIP = java.net.InetAddress.getLocalHost().getHostAddress();
            } catch (java.net.UnknownHostException exception) {
                hostIP = "Unknown";
            }

            LobbyView lobbyView = new LobbyView(playerName, maxPlayers, port, hostIP);

            // Keep a reference to the controller so the coordinator
            // can request UI refreshes when players join or disconnect.
            LobbyController lobbyController = new LobbyController(
                    lobbyView,
                    stage,
                    hostServer,
                    lobbyManager,
                    lobbyCoordinator
            );

            lobbyCoordinator.setLobbyController(lobbyController);

            // Display the lobby after initialization succeeds.
            stage.getScene().setRoot(lobbyView.getRoot());

        } catch (IOException | RuntimeException exception) {
            stopServer();
            showError("Could not create the lobby: "
                    + exception.getMessage());
        }
    }

    /**
     * Stops the server and returns to the main menu.
     */
    private void goBack() {
        stopServer();

        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        stage.getScene().setRoot(mainMenuView.getRoot());
    }

    /**
     * Stops the host server and clears the lobby references.
     */
    private void stopServer() {
        if (hostServer != null) {
            try {
                hostServer.stop();
            } catch (IOException exception) {
                showError("Could not stop the server: "
                        + exception.getMessage());
            }

            hostServer = null;
            lobbyManager = null;
            lobbyCoordinator = null;
        }
    }

    /**
     * Displays an error dialog.
     *
     * @param message the error description
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Host Game Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
