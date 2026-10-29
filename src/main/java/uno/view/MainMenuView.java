package uno.view;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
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
    private final Button exitButton;

    public MainMenuView() {
        root = new VBox();
        root.getStyleClass().add("screen");

        BorderPane layout = new BorderPane();
        VBox.setVgrow(layout, Priority.ALWAYS);

        // Top-left Rules and top-right Exit.
        rulesButton = new Button("? Rules");
        exitButton = new Button("X Exit");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topRow = new HBox(rulesButton, spacer, exitButton);
        topRow.setAlignment(Pos.CENTER);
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

        // JavaFX version in the bottom-left corner.
        String version = System.getProperty(
                "javafx.version", "unknown"
        );

        Label versionLabel = new Label("JavaFX " + version);
        versionLabel.getStyleClass().add("secondary-label");

        HBox footer = new HBox(versionLabel);
        footer.setAlignment(Pos.BOTTOM_LEFT);
        footer.getStyleClass().add("menu-footer");
        layout.setBottom(footer);

        root.getChildren().add(layout);

        rulesButton.setOnAction(event -> showRules());
        exitButton.setOnAction(event -> Platform.exit());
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
                        + "may play that card or press Draw Card again to "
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

    public Button getExitButton() {
        return exitButton;
    }
}