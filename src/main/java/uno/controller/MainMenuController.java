
package uno.controller;

import javafx.stage.Stage;
import uno.view.HostGameView;
import uno.view.JoinGameView;
import uno.view.MainMenuView;

public class MainMenuController {

    private final MainMenuView view;
    private final Stage stage;

    public MainMenuController(MainMenuView view, Stage stage) {
        this.view = view;
        this.stage = stage;

        setupButtonActions();
    }

    private void setupButtonActions() {
        view.getHostButton().setOnAction(event -> openHostGame());
        view.getJoinButton().setOnAction(event -> openJoinGame());
        view.getRulesButton().setOnAction(
                event -> RulesDialog.showMenuRules(stage)
        );
    }

    private void openHostGame() {
        HostGameView hostGameView = new HostGameView();
        new HostGameController(hostGameView, stage);
        stage.getScene().setRoot(hostGameView.getRoot());
    }

    private void openJoinGame() {
        JoinGameView joinView = new JoinGameView();
        new JoinGameController(joinView, stage);
        stage.getScene().setRoot(joinView.getRoot());
    }
}
