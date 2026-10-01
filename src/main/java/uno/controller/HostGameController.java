package uno.controller;

import javafx.stage.Stage;
import uno.view.GameView;
import uno.view.HostGameView;
import uno.view.MainMenuView;

/**
 *handles host ui interaction
 */
public class HostGameController {

    private final HostGameView view;
    private final Stage stage;

    public HostGameController(HostGameView view, Stage stage) {
        this.view = view;
        this.stage = stage;

        setupButtonActions();
    }

    private void setupButtonActions() {
        view.getStartButton().setOnAction(event -> startGame());
        view.getBackButton().setOnAction(event -> goBack());
    }

    private void startGame() {
        GameView gameView = new GameView();
        // Connect the game screen to its controller.
        new GameController(gameView, stage);
        stage.getScene().setRoot(gameView.getRoot());
    }

    private void goBack() {
        MainMenuView mainMenuView = new MainMenuView();

        new MainMenuController(mainMenuView, stage);

        stage.getScene().setRoot(mainMenuView.getRoot());
    }
}