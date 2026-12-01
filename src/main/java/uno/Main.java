package uno;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import uno.controller.MainMenuController;
import uno.controller.SoundController;
import uno.view.MainMenuView;

import java.net.URL;
import java.util.Objects;

public class Main extends Application {

    private SoundController sounds;

    @Override
    public void start(Stage stage) {
        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        SoundEffects.load();
        Scene scene = new Scene(mainMenuView.getRoot(), 900, 720);
        URL stylesheet = Objects.requireNonNull(
                getClass().getResource("/uno.css"),
                "uno.css is missing from src/main/resources"
        );
        scene.getStylesheets().add(stylesheet.toExternalForm());

        stage.setTitle("UNO");
        stage.setScene(scene);
        stage.setResizable(true);
        stage.setMinWidth(640);
        stage.setMinHeight(540);

        sounds = new SoundController(scene);

        stage.show();
    }

    @Override
    public void stop() {
        if (sounds != null) {
            sounds.stop();
        }
        SoundEffects.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
