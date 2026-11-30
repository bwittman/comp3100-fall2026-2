package uno.view;

import javafx.geometry.Pos;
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