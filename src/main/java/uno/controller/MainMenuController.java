package uno.controller;
import javafx.stage.Stage;
import uno.view.HostGameView;
import  uno.view.MainMenuView;
import uno.controller.HostGameController;
/**
 * Handling main menu user interaction
 *  */
public class MainMenuController {
    private final MainMenuView view;
    private final Stage stage;
    public MainMenuController(MainMenuView view, Stage stage) {
        this.view = view;
        this.stage = stage;

        setupButtonActions(); //on click of button
    }
    private void setupButtonActions(){
        view.getHostButton().setOnAction(event->openHostGame()); //on host button click
    }

    private void openHostGame(){
        HostGameView hostGameView = new HostGameView();
        new HostGameController(hostGameView, stage); //create host controller
        stage.getScene().setRoot(hostGameView.getRoot());
    }
}
