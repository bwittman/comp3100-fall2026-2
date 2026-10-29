package uno.controller;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import javafx.util.Duration;
import uno.view.MainMenuView;

import java.io.IOException;

/**
 * Ends a hosted game for everyone: tells the players, stops the server,
 * and either returns to the main menu (Exit Game button) or closes the
 * whole program (window X button).
 */
final class HostShutdown {

    private final Stage stage;
    private final HostServer hostServer;
    private final Runnable stopGame;
    private boolean closing = false;

    /**
     * @param stopGame called first, to stop anything that could still
     *                 change the game (bot timers, game-over flag)
     */
    HostShutdown(Stage stage, HostServer hostServer, Runnable stopGame) {
        this.stage = stage;
        this.hostServer = hostServer;
        this.stopGame = stopGame;
    }

    /** Closing the window ends the game for everyone and quits. */
    void installWindowCloseHandler() {
        stage.setOnCloseRequest(event -> {
            event.consume();
            end(true);
        });
    }

    /** Exit Game button: asks first, then ends the game for everyone. */
    void confirmAndEnd() {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Exit Game");
        confirmation.setHeaderText("End the game for everyone?");
        confirmation.setContentText(
                "The server will stop and all players will be sent "
                        + "back to the main menu.");

        confirmation.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                end(false);
            }
        });
    }

    /**
     * @param quitProgram true when the host closed the window (X button):
     *                    the whole program then exits instead of showing
     *                    the main menu.
     */
    private void end(boolean quitProgram) {
        if (closing) {
            return; // already shutting down (e.g. X clicked twice)
        }
        closing = true;

        stopGame.run();

        // Tell the clients this was on purpose, not a lost connection.
        hostServer.broadcast(new NetworkResponse(
                NetworkResponse.ResponseType.GAME_ENDED,
                "The host ended the game.",
                null,
                null
        ));

        // Give the message a moment to arrive before the sockets close.
        PauseTransition closeDelay =
                new PauseTransition(Duration.millis(400));
        closeDelay.setOnFinished(event -> {
            if (quitProgram) {
                stopServerAndQuit();
            } else {
                stopServerAndReturnToMenu();
            }
        });
        closeDelay.play();
    }

    private void stopServerAndQuit() {
        stopServer();

        Platform.exit();
        System.exit(0); // makes sure no leftover java.exe stays running
    }

    private void stopServerAndReturnToMenu() {
        stage.setOnCloseRequest(null); // back to normal window closing

        stopServer();

        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        stage.getScene().setRoot(mainMenuView.getRoot());
    }

    private void stopServer() {
        try {
            hostServer.stop();
        } catch (IOException exception) {
            System.err.println(
                    "Could not stop the server: " + exception.getMessage());
        }
    }
}