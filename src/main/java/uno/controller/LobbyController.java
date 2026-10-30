package uno.controller;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;
import uno.view.LobbyView;
import uno.view.MainMenuView;

public class LobbyController {

    private final LobbyView view;
    private final Stage stage;
    private final HostServer hostServer;
    private final LobbyManager lobbyManager;
    private final LobbyCoordinator lobbyCoordinator;

    public LobbyController(
            LobbyView view,
            Stage stage,
            HostServer hostServer,
            LobbyManager lobbyManager,
            LobbyCoordinator lobbyCoordinator) {

        this.view = view;
        this.stage = stage;
        this.hostServer = hostServer;
        this.lobbyManager = lobbyManager;
        this.lobbyCoordinator = lobbyCoordinator;

        installLobbyCloseHandler();
        setupButtonActions();
        refreshLobby();
    }

    private void setupButtonActions() {
        view.getAddAIButton().setOnAction(event -> addAIPlayer());
        view.getStartGameButton().setOnAction(event -> startGame());
        view.getCancelButton().setOnAction(event -> closeLobby());
    }

    /**
     * Adds an AI player using the first available AI name.
     */
    private void addAIPlayer() {
        if (lobbyManager.isFull()) {
            showMessage("The lobby is full.");
            return;
        }

        int number = 1;
        String aiName;

        do {
            aiName = "AI " + number;
            number++;
        } while (containsName(aiName));

        try {
            lobbyManager.addAI(aiName);
            refreshLobby();
            lobbyCoordinator.broadcastLobbyUpdate();
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    /**
     * Checks whether a player name is already in use.
     */
    private boolean containsName(String name) {
        for (LobbyPlayer player : lobbyManager.getPlayers()) {
            if (player.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Rebuilds the player list and adds the appropriate controls.
     */
    public void refreshLobby() {
        view.getPlayerList().getChildren().clear();

        for (LobbyPlayer player : lobbyManager.getPlayers()) {
            HBox playerRow = new HBox(10);
            playerRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

            String description;

            switch (player.getType()) {
                case HOST:
                    description = player.getName() + " (Host / You)";
                    break;
                case AI:
                    description = player.getName() + " (AI)";
                    break;
                default:
                    description = player.getName() + " (Human)";
                    break;
            }

            Label playerLabel = new Label(description);
            HBox.setHgrow(playerLabel, Priority.ALWAYS);
            playerRow.getChildren().add(playerLabel);

            if (player.getType() == LobbyPlayer.PlayerType.HUMAN) {
                Button kickButton = new Button("Kick");

                kickButton.setOnAction(event -> kickPlayer(player));

                playerRow.getChildren().add(kickButton);

            } else if (player.getType() == LobbyPlayer.PlayerType.AI) {
                Button removeButton = new Button("Remove");

                removeButton.setOnAction(event -> removeAIPlayer(player));

                playerRow.getChildren().add(removeButton);
            }

            view.getPlayerList().getChildren().add(playerRow);
        }

        int playerCount = lobbyManager.getPlayers().size();

        view.getStatusLabel().setText(
                "Players: " + playerCount + "/"
                        + lobbyManager.getMaxPlayers());

        view.getStartGameButton().setText(
                "Start Game (" + playerCount + "/"
                        + lobbyManager.getMaxPlayers() + ")");

        view.getAddAIButton().setDisable(lobbyManager.isFull());
        view.getStartGameButton().setDisable(!lobbyManager.canStart());
    }

    /**
     * Kicks a remote human player and refreshes the lobby.
     */
    private void kickPlayer(LobbyPlayer player) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Kick Player");
        confirmation.setHeaderText(
                "Kick " + player.getName() + "?");
        confirmation.setContentText(
                "This will disconnect the player from the lobby.");

        confirmation.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                try {
                    lobbyCoordinator.kickPlayer(player.getClientId());
                } catch (Exception exception) {
                    showError(
                            "Could not kick player: "
                                    + exception.getMessage());
                }

                refreshLobby();
            }
        });
    }

    /**
     * Removes an AI player from the lobby.
     */
    private void removeAIPlayer(LobbyPlayer player) {
        lobbyManager.removeAI(player.getName());

        refreshLobby();
        lobbyCoordinator.broadcastLobbyUpdate();
    }

    /**
     * Updates the lobby safely from a networking thread.
     */
    public void refreshLobbyFromNetwork() {
        Platform.runLater(this::refreshLobby);
    }

    /**
     * Starts the multiplayer game and notifies connected clients.
     */
    private void startGame() {
        try {
            // Prevent incoming messages from using lobby handlers
            // while the game controller is being installed.
            synchronized (hostServer) {
                lobbyCoordinator.markGameStarted();

                view.getStartGameButton().setDisable(true);
                view.getAddAIButton().setDisable(true);
                view.getStatusLabel().setText("Starting game...");

                new MultiplayerGameController(
                        stage,
                        lobbyManager,
                        hostServer,
                        this::returnToLobby
                );
            }

        } catch (IllegalStateException exception) {
            showError(exception.getMessage());
        } catch (Exception exception) {
            showError(
                    "Could not start the game: "
                            + exception.getMessage());
        }
    }

    /**
     * Restores the host lobby after a completed match.
     */
    private void returnToLobby() {
        installLobbyCloseHandler();
        lobbyCoordinator.resumeLobby();
        refreshLobby();

        stage.getScene().setRoot(view.getRoot());
    }

    /**
     * Stops the server if the host closes the lobby window.
     * Replaces the previous match's window-close handler.
     */
    private void installLobbyCloseHandler() {
        stage.setOnCloseRequest(event -> {
            try {
                hostServer.stop();
            } catch (Exception exception) {
                System.out.println(
                        "Error stopping server: "
                                + exception.getMessage());
            }
        });
    }

    /**
     * Stops the server and returns the host to the main menu.
     */
    private void closeLobby() {
        stage.setOnCloseRequest(null);

        try {
            hostServer.stop();
        } catch (Exception exception) {
            showError(
                    "Error stopping server: "
                            + exception.getMessage());
        }

        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);

        stage.getScene().setRoot(mainMenuView.getRoot());
    }

    private void showMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("UNO Lobby");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("UNO Lobby Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}