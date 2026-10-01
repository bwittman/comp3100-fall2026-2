package uno;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import uno.controller.MainMenuController;
import uno.view.MainMenuView;

/**
 * You run main to run the app.
 * Starts JavaFx
 * All screen specific UI is handled by view classes (so not here)
 * */

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        MainMenuView mainMenuView = new MainMenuView();
        MainMenuController mainMenuController = new MainMenuController(mainMenuView,stage);
        Scene scene = new Scene(mainMenuView.getRoot(), 900, 720);

        //add css
        scene.getStylesheets().add(getClass().getResource("/uno/styles.css").toExternalForm());
        stage.setTitle("UNO");
        stage.setScene(scene);
        stage.setResizable(false);

        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}