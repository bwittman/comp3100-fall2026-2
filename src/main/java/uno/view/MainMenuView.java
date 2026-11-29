package uno.view;

import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Displays the main menu.
 * MainMenuController handles Host Game and Join Game navigation.
 */
public class MainMenuView {

    private final VBox root;
    private final Button hostButton;
    private final Button joinButton;
    private final Button rulesButton;

    public MainMenuView() {
        root = new VBox();
        root.getStyleClass().add("screen");
        root.getStyleClass().add("main-menu-screen");

        BorderPane layout = new BorderPane();
        VBox.setVgrow(layout, Priority.ALWAYS);

        // Rules button at the top left.
        rulesButton = new Button("[?] Rules");

        HBox topRow = new HBox(rulesButton);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Button musicButton = new Button("Mute Music");
        musicButton.setId("music-button");
        topRow.getChildren().add(musicButton);

        layout.setTop(topRow);

        // Centered title and navigation.
        Label title = new Label("UNO");
        title.getStyleClass().add("menu-title");

        hostButton = new Button("Host Game");
        hostButton.getStyleClass().addAll(
                "menu-button", "button-primary"
        );

        joinButton = new Button("Join Game");
        joinButton.getStyleClass().add("menu-button");

        VBox center = new VBox(20, title, hostButton, joinButton);
        center.setAlignment(Pos.CENTER);
        layout.setCenter(center);

        root.getChildren().add(layout);

        rulesButton.setOnAction(event -> showRules());
    }

    private void showRules() {
        Alert rules = new Alert(Alert.AlertType.INFORMATION);
        rules.setTitle("UNO Rules");
        rules.setHeaderText("How to Play");

        rules.setContentText(
                "Goal: Be the first player to empty your hand.\n\n"
                        + "Each player starts with 7 cards. Play a card that "
                        + "matches the active color or the top card's number "
                        + "or symbol.\n\n"
                        + "Skip: The next player loses their turn.\n\n"
                        + "Reverse: Changes the direction of play. With two "
                        + "players, it acts like Skip.\n\n"
                        + "Draw Two: The next player draws 2 cards and "
                        + "loses their turn.\n\n"
                        + "Wild: Choose the next active color.\n\n"
                        + "Wild Draw Four: Choose a color. The next player "
                        + "draws 4 cards and loses their turn. You may play "
                        + "this only when you have no card matching the "
                        + "active color.\n\n"
                        + "Drawing: Draw one card. If it is playable, you "
                        + "may play that card or press Keep Card to "
                        + "keep it and pass. An unplayable drawn card "
                        + "automatically ends your turn."
        );

        if (root.getScene() != null) {
            rules.initOwner(root.getScene().getWindow());
        }

        rules.getDialogPane().setPrefWidth(540);
        rules.showAndWait();
    }

    public VBox getRoot() {
        return root;
    }

    public Button getHostButton() {
        return hostButton;
    }

    public Button getJoinButton() {
        return joinButton;
    }

    public Button getRulesButton() {
        return rulesButton;
    }
}