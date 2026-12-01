package uno.controller;

import javafx.event.ActionEvent;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import uno.BackgroundMusic;
import uno.SoundEffects;

/**
 * Handles the click sound, the background music for each screen,
 * and the Music on/off button shown on every screen.
 */
public class SoundController {

    private final BackgroundMusic music = new BackgroundMusic();

    public SoundController(Scene scene) {
        scene.addEventFilter(ActionEvent.ACTION, event -> {
            if (event.getTarget() instanceof Button button
                    && !button.getStyleClass().contains("uno-card")
                    && !button.getStyleClass().contains("gameplay-button")) {
                SoundEffects.play(SoundEffects.Effect.BUTTON_CLICK);
            }
        });

        scene.rootProperty().addListener(
                (observable, oldRoot, newRoot) -> updateScreen(newRoot)
        );
        updateScreen(scene.getRoot());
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

    /** Stops the music when the application closes. */
    public void stop() {
        music.stop();
    }
}
