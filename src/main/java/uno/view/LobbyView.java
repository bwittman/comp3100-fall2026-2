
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
 * Displays the multiplayer UNO lobby.
 * Shows connection information, participants, and lobby controls.
 */
public class LobbyView {

    private final BorderPane root;
    private final Label hostInfoLabel;
    private final Label statusLabel;
    private final VBox playerList;
    private final Button addAIButton;
    private final Button startGameButton;
    private final Button cancelButton;

    /**
     * Builds the lobby layout using the host's game settings.
     *
     * @param hostName the name of the host
     * @param maxPlayers the maximum number of participants
     * @param port the port used by the server
     * @param hostIP the host's local network IP address
     */
    public LobbyView(
            String hostName,
            int maxPlayers,
            int port,
            String hostIP) {

        root = new BorderPane();
        root.setPadding(new Insets(12));
        root.setStyle("-fx-background-color: white;");

        // Top bar: lobby name and connection details.
        hostInfoLabel = new Label(
                "Lobby     |     Host IP: " + hostIP
                        + "     |     Port: " + port);

        hostInfoLabel.setMaxWidth(Double.MAX_VALUE);
        hostInfoLabel.setAlignment(Pos.CENTER);
        hostInfoLabel.setPadding(new Insets(10));
        hostInfoLabel.setStyle(
                "-fx-background-color: #e8eff9;"
                        + "-fx-border-color: #34404d;"
                        + "-fx-border-radius: 6;"
                        + "-fx-background-radius: 6;"
                        + "-fx-font-size: 15px;"
        );

        root.setTop(hostInfoLabel);
        BorderPane.setMargin(hostInfoLabel, new Insets(0, 0, 35, 0));

        // Center panel containing the player list and AI button.
        VBox lobbyPanel = new VBox(12);
        lobbyPanel.setAlignment(Pos.TOP_CENTER);
        lobbyPanel.setPadding(new Insets(0, 10, 12, 10));
        lobbyPanel.setMaxWidth(580);
        lobbyPanel.setStyle(
                "-fx-border-color: #34404d;"
                        + "-fx-border-radius: 6;"
                        + "-fx-background-radius: 6;"
        );

        statusLabel = new Label(
                "Connected Players (1/" + maxPlayers + ")");

        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.setPadding(new Insets(8));
        statusLabel.setStyle(
                "-fx-border-color: transparent transparent #34404d transparent;"
                        + "-fx-font-size: 15px;"
        );

        playerList = new VBox(12);
        playerList.setAlignment(Pos.CENTER_LEFT);
        playerList.setPadding(new Insets(20, 5, 20, 5));
        playerList.setMinHeight(150);

        Label hostLabel = new Label(
                "Player 1: " + hostName + " (Host / You)");
        hostLabel.setStyle("-fx-font-size: 14px;");
        playerList.getChildren().add(hostLabel);

        addAIButton = new Button("+ Add AI Player");
        styleButton(addAIButton);
        addAIButton.setOnAction(event ->
                addAIButton.setDisable(true));

        HBox aiButtonRow = new HBox(addAIButton);
        aiButtonRow.setAlignment(Pos.CENTER_LEFT);

        lobbyPanel.getChildren().addAll(
                statusLabel,
                playerList,
                aiButtonRow
        );

        root.setCenter(lobbyPanel);
        BorderPane.setAlignment(lobbyPanel, Pos.TOP_CENTER);

        // Bottom actions stay separated from the player panel.
        cancelButton = new Button("< Leave Lobby");
        startGameButton = new Button("Start Game (1/" + maxPlayers + ")");

        styleButton(cancelButton);
        styleButton(startGameButton);

        startGameButton.setDisable(true);

        HBox bottomBar = new HBox();
        bottomBar.setAlignment(Pos.CENTER);
        bottomBar.setPadding(new Insets(25, 20, 5, 20));
        bottomBar.setSpacing(10);

        HBox.setHgrow(cancelButton, Priority.ALWAYS);
        HBox.setHgrow(startGameButton, Priority.ALWAYS);

        bottomBar.getChildren().addAll(cancelButton, startGameButton);

        // Push the two actions to opposite ends of the bottom bar.
        cancelButton.setMaxWidth(Double.MAX_VALUE);
        startGameButton.setMaxWidth(Double.MAX_VALUE);
        cancelButton.setAlignment(Pos.CENTER);
        startGameButton.setAlignment(Pos.CENTER);

        root.setBottom(bottomBar);
    }

    /**
     * Applies a consistent appearance to the lobby buttons.
     *
     * @param button the button to style
     */
    private void styleButton(Button button) {
        button.setStyle(
                "-fx-background-color: white;"
                        + "-fx-border-color: #34404d;"
                        + "-fx-border-radius: 8;"
                        + "-fx-background-radius: 8;"
                        + "-fx-font-size: 14px;"
                        + "-fx-padding: 6 12 6 12;"
        );
    }

    /**
     * Returns the lobby's root layout.
     *
     * @return the root node
     */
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
