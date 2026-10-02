package uno.controller;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import uno.view.HostGameView;
import  uno.view.MainMenuView;
import uno.controller.HostGameController;

import javax.swing.*;

//handling main menu user interaction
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
        //remove this later on final game
        view.getJoinButton().setOnAction(event -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Join Game");
            alert.setHeaderText(null);
            alert.setContentText("Currently in progress.");
            alert.showAndWait();
        });
    }

    private void openHostGame(){
        HostGameView hostGameView = new HostGameView();
        new HostGameController(hostGameView, stage); //create host controller
        stage.getScene().setRoot(hostGameView.getRoot());
    }
}
