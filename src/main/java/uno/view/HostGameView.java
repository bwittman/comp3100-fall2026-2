package uno.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Displays the host game setup screen.
 * Responsible only for the layout.
 */
public class HostGameView {

    private final VBox root;
    private final Button startButton;
    private final Button backButton;
    public HostGameView() {
        root = new VBox(20);
        root.setAlignment(Pos.CENTER);

        Label title = new Label("UNO");
        //make game title bold
        title.getStyleClass().add("game-title");
        //for the prototype you can only play with one ai player
         startButton = new Button("Start Game");
         backButton = new Button("Back");

         //we do not have host game button yet this is just prototype
         startButton.setPrefWidth(180);
         backButton.setPrefWidth(180);
        root.getChildren().addAll(
                title,
                startButton,
                backButton
        );
    }

    public VBox getRoot() {
        return root;
    }

    public Button getStartButton() {
        return startButton;
    }

    public Button getBackButton() {
        return backButton;
    }

}