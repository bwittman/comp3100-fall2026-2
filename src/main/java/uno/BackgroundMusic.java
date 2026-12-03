package uno;

import javafx.scene.Parent;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.io.SequenceInputStream;
import java.net.URL;

/**
 * Plays looping background music for the current screen: lobby music
 * on the menus and lobbies, game music during a match.
 */
public final class BackgroundMusic {
    private enum Track {
        SILENT,
        LOBBY,
        GAME
    }

    private Track currentTrack = Track.SILENT;
    private Clip clip;
    private boolean muted;

    /** Mutes or unmutes. Unmuting resumes the current track. */
    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        if (this.muted == muted) {
            return;
        }

        this.muted = muted;

        if (clip != null) {
            if (muted) {
                clip.stop();
            } else {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        }
    }

    /**
     * Switches to the track for this screen. Does nothing if that track is
     * already playing, so it is safe to call on every screen change.
     */
    public void updateFor(Parent root) {
        Track requestedTrack = trackFor(root);

        if (requestedTrack != currentTrack) {
            stop();
            currentTrack = requestedTrack;
        }

        if (muted || clip != null || currentTrack == Track.SILENT) {
            return;
        }

        try {
            if (currentTrack == Track.GAME) {
                playGameMusic();
            } else {
                try (AudioInputStream lobby = openTrack("lobby_music.wav")) {
                    playClip(lobby, 0);
                }
            }
        } catch (IOException | UnsupportedAudioFileException |
                 LineUnavailableException | IllegalArgumentException exception) {
            stop();
            System.err.println("Could not play music: " + exception);
        }
    }

    /** Picks the track from the screen's style classes. */
    private Track trackFor(Parent root) {
        if (root.getStyleClass().contains("game-screen")) {
            return Track.GAME;
        }

        if (root.getStyleClass().contains("main-menu-screen")
                || root.getStyleClass().contains("lobby-screen")
                || root.lookup(".host-setup-panel") != null
                || root.lookup(".join-setup-panel") != null
                || root.lookup(".results-panel") != null) {
            return Track.LOBBY;
        }
        return Track.SILENT;
    }

    /**
     * Joins the intro and the loop into one clip that loops from the end
     * of the intro, so the intro plays only once.
     */
    private void playGameMusic()
            throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        try (AudioInputStream intro = openTrack("game.wav");
             AudioInputStream loop = openTrack("game_music_loop.wav")) {

            if (!intro.getFormat().matches(loop.getFormat())) {
                throw new IOException("Game WAV files must have matching audio settings.");
            }

            long introFrames = intro.getFrameLength();
            long loopFrames = loop.getFrameLength();

            if (introFrames <= 0 || loopFrames <= 0) {
                throw new IOException("Both game WAV files must contain audio.");
            }

            try (AudioInputStream joined = new AudioInputStream(
                    new SequenceInputStream(intro, loop),
                    intro.getFormat(),
                    introFrames + loopFrames)) {
                playClip(joined, Math.toIntExact(introFrames));
            }
        }
    }

    /** Opens a clip, lowers its volume by 12 dB and loops it. */
    private void playClip(AudioInputStream audio, int loopStart)
            throws IOException, LineUnavailableException {
        clip = AudioSystem.getClip();
        clip.open(audio);
        clip.setLoopPoints(loopStart, -1);

        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl)
                    clip.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(Math.max(gain.getMinimum(),
                    Math.min(gain.getMaximum(), -12.0f)));
        }

        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /** Opens a WAV file from src/main/resources/audio. */
    private AudioInputStream openTrack(String name)
            throws IOException, UnsupportedAudioFileException {
        URL resource = BackgroundMusic.class.getResource("/audio/" + name);

        if (resource == null) {
            throw new IOException("Missing audio file: " + name);
        }
        return AudioSystem.getAudioInputStream(resource);
    }

    /** Stops and releases the current clip. */
    public void stop() {
        if (clip != null) {
            clip.close();
            clip = null;
        }
        currentTrack = Track.SILENT;
    }
}
