package uno.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Displays the host's multiplayer lobby.
 * LobbyController handles the button actions and player updates.
 */
public class LobbyView {

    private final BorderPane root;
    private final Label hostInfoLabel;
    private final Label statusLabel;
    private final VBox playerList;
    private final Button addAIButton;
    private final Button startGameButton;
    private final Button cancelButton;

    public LobbyView(
            String hostName,
            int maxPlayers,
            int port,
            String hostIP) {

        root = new BorderPane();
        root.setPadding(new Insets(12));
        root.getStyleClass().add("lobby-screen");

        // Top bar with connection information.
        hostInfoLabel = new Label(
                "Lobby     |     Host IP: " + hostIP);

        hostInfoLabel.setMaxWidth(Double.MAX_VALUE);
        hostInfoLabel.setAlignment(Pos.CENTER);
        hostInfoLabel.setPadding(new Insets(10));
        hostInfoLabel.getStyleClass().add("lobby-top-bar");

        root.setTop(hostInfoLabel);
        BorderPane.setMargin(
                hostInfoLabel,
                new Insets(0, 0, 35, 0)
        );

        // Main lobby panel.
        VBox lobbyPanel = new VBox(12);
        lobbyPanel.setAlignment(Pos.TOP_CENTER);
        lobbyPanel.setPadding(new Insets(0, 10, 12, 10));
        lobbyPanel.setMaxWidth(580);
        lobbyPanel.getStyleClass().add("lobby-panel");

        statusLabel = new Label(
                "Connected Players (1/" + maxPlayers + ")");

        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.setPadding(new Insets(8));
        statusLabel.getStyleClass().add("lobby-status");

        // The controller rebuilds this list when players change.
        playerList = new VBox(12);
        playerList.setAlignment(Pos.CENTER_LEFT);
        playerList.setPadding(new Insets(20, 5, 20, 5));
        playerList.setMinHeight(150);

        Label hostLabel = new Label(
                "Player 1: " + hostName + " (Host / You)");

        hostLabel.getStyleClass().add("lobby-player-label");
        playerList.getChildren().add(hostLabel);

        addAIButton = new Button("+ Add AI Player");
        addAIButton.getStyleClass().add("lobby-button");

        HBox aiButtonRow = new HBox(addAIButton);
        aiButtonRow.setAlignment(Pos.CENTER_LEFT);

        lobbyPanel.getChildren().addAll(
                statusLabel,
                playerList,
                aiButtonRow
        );

        root.setCenter(lobbyPanel);
        BorderPane.setAlignment(lobbyPanel, Pos.TOP_CENTER);

        // Bottom navigation.
        cancelButton = new Button("< Leave Lobby");
        startGameButton = new Button(
                "Start Game (1/" + maxPlayers + ")");

        cancelButton.getStyleClass().add("lobby-button");
        startGameButton.getStyleClass().add("lobby-button");
        startGameButton.setDisable(true);

        HBox bottomBar = new HBox();
        bottomBar.setAlignment(Pos.CENTER);
        bottomBar.setPadding(new Insets(25, 20, 5, 20));
        bottomBar.setSpacing(10);

        HBox.setHgrow(cancelButton, Priority.ALWAYS);
        HBox.setHgrow(startGameButton, Priority.ALWAYS);

        cancelButton.setMaxWidth(Double.MAX_VALUE);
        startGameButton.setMaxWidth(Double.MAX_VALUE);

        cancelButton.setAlignment(Pos.CENTER);
        startGameButton.setAlignment(Pos.CENTER);

        bottomBar.getChildren().addAll(
                cancelButton,
                startGameButton
        );

        root.setBottom(bottomBar);
    }

    public Parent getRoot() {
        return root;
    }

    public Label getHostInfoLabel() {
        return hostInfoLabel;
    }

    public Label getStatusLabel() {
        return statusLabel;
    }

    public VBox getPlayerList() {
        return playerList;
    }

    public Button getAddAIButton() {
        return addAIButton;
    }

    public Button getStartGameButton() {
        return startGameButton;
    }

    public Button getCancelButton() {
        return cancelButton;
    }
}