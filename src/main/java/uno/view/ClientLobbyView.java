package uno.view;

import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
 * Displays the client lobby while waiting for the host.
 * ClientLobbyController handles updates and leaving the lobby.
 */
public class ClientLobbyView {

    private final VBox root;
    private final Label statusLabel;
    private final VBox playerList;
    private final Button leaveButton;

    public ClientLobbyView() {
        // Keep VBox as the root for compatibility with the controller.
        root = new VBox();
        root.getStyleClass().addAll("screen", "lobby-screen");

        BorderPane layout = new BorderPane();
        VBox.setVgrow(layout, Priority.ALWAYS);
        root.getChildren().add(layout);

        Label topBar = new Label("Lobby");
        topBar.setMaxWidth(Double.MAX_VALUE);
        topBar.setAlignment(Pos.CENTER);
        topBar.getStyleClass().add("lobby-top-bar");
        layout.setTop(topBar);

        // The controller writes player counts and connection status here.
        statusLabel = new Label("Waiting for lobby updates...");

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
        heading.setWrapText(true);
        heading.getStyleClass().add("lobby-status");

        playerList = new VBox(12);
        playerList.setFillWidth(true);
        playerList.getStyleClass().add("lobby-player-list");

        // Style the player labels added by the controller.
        playerList.getChildren().addListener(
                (ListChangeListener<Node>) change -> {
                    while (change.next()) {
                        if (change.wasAdded()) {
                            for (Node node : change.getAddedSubList()) {
                                stylePlayerLabel(node);
                            }
                        }
                    }
                }
        );

        VBox lobbyPanel = new VBox(20, heading, playerList);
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

        layout.setCenter(centerScroll);

        leaveButton = NavButtons.back("Leave Lobby");

        Label waitingLabel = new Label("Waiting for host to start...");
        waitingLabel.getStyleClass().add("client-waiting-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bottomBar = new HBox(
                16, leaveButton, spacer, waitingLabel
        );
        bottomBar.setAlignment(Pos.CENTER);
        bottomBar.getStyleClass().add("lobby-bottom-bar");

        // Music sits next to the waiting message, on the right.
        bottomBar.getChildren().add(2, NavButtons.music());

        layout.setBottom(bottomBar);
    }

    private void stylePlayerLabel(Node node) {
        if (node instanceof Label label) {
            label.setMaxWidth(Double.MAX_VALUE);
            label.setAlignment(Pos.CENTER_LEFT);
            label.setWrapText(true);
            label.getStyleClass().addAll(
                    "lobby-player-row",
                    "lobby-player-label"
            );
        }
    }

    public VBox getRoot() {
        return root;
    }

    public Label getStatusLabel() {
        return statusLabel;
    }

    public VBox getPlayerList() {
        return playerList;
    }

    public Button getLeaveButton() {
        return leaveButton;
    }
}