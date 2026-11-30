package uno.view;

import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Displays the host lobby.
 * LobbyController manages players and button actions.
 */
public class LobbyView {

    private final BorderPane root;
    private final Label statusLabel;
    private final VBox playerList;
    private final Button addAIButton;
    private final Button startGameButton;
    private final Button cancelButton;

    public LobbyView(
            String hostName,
            int maxPlayers,
            String hostIP) {

        root = new BorderPane();
        root.getStyleClass().addAll("screen", "lobby-screen");

        // Show the host address without displaying the port.
        Label hostInfoLabel = new Label(
                "Lobby     |     Host IP: " + hostIP
        );

        hostInfoLabel.setMaxWidth(Double.MAX_VALUE);
        hostInfoLabel.setAlignment(Pos.CENTER);
        hostInfoLabel.setWrapText(true);
        hostInfoLabel.getStyleClass().add("lobby-top-bar");
        root.setTop(hostInfoLabel);

        // The controller updates this label through getStatusLabel().
        statusLabel = new Label("Players: 1/" + maxPlayers);

        // Present the controller's count as the panel heading.
        Label heading = new Label();
        heading.textProperty().bind(
                Bindings.createStringBinding(
                        () -> {
                            String text = statusLabel.getText();

                            if (text != null
                                    && text.startsWith("Players: ")) {
                                return "Connected Players ("
                                        + text.substring("Players: ".length())
                                        + ")";
                            }

                            return text == null ? "" : text;
                        },
                        statusLabel.textProperty()
                )
        );

        heading.setMaxWidth(Double.MAX_VALUE);
        heading.setAlignment(Pos.CENTER);
        heading.getStyleClass().add("lobby-status");

        playerList = new VBox(12);
        playerList.setFillWidth(true);
        playerList.getStyleClass().add("lobby-player-list");

        // Style rows whenever the controller rebuilds the list.
        playerList.getChildren().addListener(
                (ListChangeListener<Node>) change -> {
                    while (change.next()) {
                        if (change.wasAdded()) {
                            for (Node row : change.getAddedSubList()) {
                                stylePlayerRow(row);
                            }
                        }
                    }
                }
        );

        Label hostLabel = new Label(hostName + " (Host / You)");
        HBox hostRow = new HBox(hostLabel);
        playerList.getChildren().add(hostRow);

        addAIButton = new Button("+ Add AI Player");
        addAIButton.getStyleClass().add("add-ai-button");
        addAIButton.setMaxWidth(Double.MAX_VALUE);

        // Full width, directly under the player list.
        HBox addAIRow = new HBox(addAIButton);
        HBox.setHgrow(addAIButton, Priority.ALWAYS);

        VBox lobbyPanel = new VBox(
                20, heading, playerList, addAIRow
        );
        lobbyPanel.getStyleClass().add("lobby-panel");
        lobbyPanel.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane center = new StackPane(lobbyPanel);
        center.getStyleClass().add("lobby-center");
        center.setMinHeight(Region.USE_PREF_SIZE);

        ScrollPane centerScroll = new ScrollPane(center);
        centerScroll.setFitToWidth(true);
        centerScroll.setFitToHeight(true);
        centerScroll.setMinSize(0, 0);
        centerScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        centerScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        centerScroll.getStyleClass().add("hand-scroll");

        root.setCenter(centerScroll);

        // Bottom navigation.
        cancelButton = NavButtons.back("Leave Lobby");

        startGameButton = new Button(
                "Start Game (1/" + maxPlayers + ")"
        );
        startGameButton.getStyleClass().add("button-primary");
        startGameButton.setDisable(true);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bottomBar = new HBox(
                16, cancelButton, spacer, startGameButton
        );
        bottomBar.setAlignment(Pos.CENTER);
        bottomBar.getStyleClass().add("lobby-bottom-bar");

        // Music sits next to Start Game, on the right.
        bottomBar.getChildren().add(2, NavButtons.music());

        root.setBottom(bottomBar);
    }

    /**
     * Applies presentation settings to controller-created rows.
     */
    private void stylePlayerRow(Node node) {
        if (node instanceof HBox row) {
            row.setAlignment(Pos.CENTER_LEFT);
            row.setMaxWidth(Double.MAX_VALUE);
            row.getStyleClass().add("lobby-player-row");

            for (Node child : row.getChildren()) {
                if (child instanceof Label label) {
                    label.setMaxWidth(Double.MAX_VALUE);
                    label.setWrapText(true);
                    label.getStyleClass().add("lobby-player-label");
                    HBox.setHgrow(label, Priority.ALWAYS);
                } else if (child instanceof Button button) {
                    button.setMinWidth(Region.USE_PREF_SIZE);
                    button.getStyleClass().add("lobby-row-button");
                }
            }
        }
    }

    public Parent getRoot() {
        return root;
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