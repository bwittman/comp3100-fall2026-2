package uno.view;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
/**
* Main menu screen (only visual layout)
* Button actions and nav are handled by controller
* */

public class MainMenuView {
    private final VBox root;
    private final Button hostButton;
    private final Button joinButton;
    //private final Button rulesButton;
    //private final Button exitButton;
    public MainMenuView(){
        root = new VBox(20); //20px vertical spacing
        root.setAlignment(Pos.CENTER);

        Label title = new Label("UNO");
        title.getStyleClass().add("game-title");
        hostButton = new Button("Host Game");
        joinButton = new Button("Join Game");
        //rulesButton = new Button("Rules");
        //exitButton = new Button("Exit");

        root.getChildren().addAll(
          title , hostButton , joinButton//,rulesButton,exitButton
        );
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
    /*
    public Button getRulesButton(){
        return rulesButton;
    }
    public Button getExitButton(){
        return exitButton;
    }
*/

}
