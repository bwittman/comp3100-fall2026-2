package uno.controller;

import javafx.stage.Stage;
import uno.view.GameView;
import uno.view.MainMenuView;

/**
 * Handles game interaction
 * <p>
 * control will later connect game ui to game engine
 */
public class GameController {

    private final GameView view;
    private final Stage stage;

    public GameController(GameView view, Stage stage) {
        this.view = view;
        this.stage = stage;

        setupButtonActions();
    }

    private void setupButtonActions() {
        view.getExitButton().setOnAction(event -> exitGame());
    }

    private void exitGame() {
        MainMenuView mainMenuView = new MainMenuView();

        new MainMenuController(mainMenuView, stage);

        stage.getScene().setRoot(mainMenuView.getRoot());
    }
}
