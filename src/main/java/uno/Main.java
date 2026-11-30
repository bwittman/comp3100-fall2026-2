package uno;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import uno.controller.MainMenuController;
import uno.view.MainMenuView;
import javafx.event.ActionEvent;

import java.net.URL;
import java.util.Objects;

public class Main extends Application {

    private final BackgroundMusic music = new BackgroundMusic();

    @Override
    public void start(Stage stage) {
        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        SoundEffects.load();
        Scene scene = new Scene(mainMenuView.getRoot(), 900, 720);
        scene.addEventFilter(ActionEvent.ACTION, event -> {
            if (event.getTarget() instanceof Button button
                    && !button.getStyleClass().contains("uno-card")
                    && !button.getStyleClass().contains("gameplay-button")) {
                SoundEffects.play(SoundEffects.Effect.BUTTON_CLICK);
            }
        });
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

        scene.rootProperty().addListener(
                (observable, oldRoot, newRoot) -> updateScreen(newRoot)
        );
        updateScreen(scene.getRoot());

        stage.show();
    }

    private void updateScreen(Parent root) {
        music.updateFor(root);

        if (root.lookup("#music-button") instanceof Button button) {
            showMusicState(button);

            button.setOnAction(event -> {
                music.setMuted(!music.isMuted());
                music.updateFor(root);
                showMusicState(button);
            });
        }
    }

    /** Shows "Music on" or "Music off" and switches the speaker icon. */
    private void showMusicState(Button button) {
        button.setText(music.isMuted() ? "Music off" : "Music on");
        button.getStyleClass().remove("music-off");

        if (music.isMuted()) {
            button.getStyleClass().add("music-off");
        }
    }

    @Override
    public void stop() {
        music.stop();
        SoundEffects.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}