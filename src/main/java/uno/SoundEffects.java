package uno;

import java.io.IOException;
import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Short sound effects, loaded once at startup and replayed on demand. */
public final class SoundEffects {
    public enum Effect {
        BUTTON_CLICK("button_click.wav"),
        PLAY_CARD("play_card.wav"),
        DRAW_CARD("draw_card.wav"),
        YOUR_TURN("your_turn.wav");

        private final String fileName;

        Effect(String fileName) {
            this.fileName = fileName;
        }
    }

    private static final Map<Effect, Clip> CLIPS = new EnumMap<>(Effect.class);

    private SoundEffects() {
    }

    /**
     * Loads every effect. A missing or broken file is skipped,
     * so the game still runs without that sound.
     */
    static void load() {
        for (Effect effect : Effect.values()) {
            URL resource = SoundEffects.class.getResource("/audio/" + effect.fileName);

            if (resource == null) {
                System.err.println("Missing audio file: " + effect.fileName);
            } else {
                loadClip(effect, resource);
            }
        }
    }

    /** Opens one sound file and stores it. A sound that fails is skipped. */
    private static void loadClip(Effect effect, URL resource) {
        Clip clip = null;
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(resource)) {
            clip = AudioSystem.getClip();
            clip.open(audio);
            CLIPS.put(effect, clip);
        } catch (IOException | UnsupportedAudioFileException
                 | LineUnavailableException | IllegalArgumentException exception) {
            if (clip != null) {
                clip.close();
            }
            System.err.println("Could not load " + effect.fileName
                    + ": " + exception);
        }
    }

    /** Plays an effect from the start, even if it is already playing. */
    public static void play(Effect effect) {
        Clip clip = CLIPS.get(effect);
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        }
    }

    /** Releases all clips when the program closes. */
    static void close() {
        for (Clip clip : CLIPS.values()) {
            clip.close();
        }
        CLIPS.clear();
    }
}
