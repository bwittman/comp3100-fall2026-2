package uno.controller;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import javafx.util.Duration;
import uno.view.MainMenuView;

import java.io.IOException;

/**
 * Ends the hosted session for everyone.
 * Can return the host to the main menu or close the program.
 */
final class HostShutdown {

    private final Stage stage;
    private final HostServer hostServer;
    private final Runnable stopGame;

    private boolean closing = false;
    private boolean confirmationOpen = false;

    /**
     * @param stopGame stops game activity before shutting down,
     *                 including bot timers
     */
    HostShutdown(
            Stage stage,
            HostServer hostServer,
            Runnable stopGame) {

        this.stage = stage;
        this.hostServer = hostServer;
        this.stopGame = stopGame;
    }

    /** Asks before closing the hosted session and the program. */
    void installWindowCloseHandler() {
        stage.setOnCloseRequest(event -> {
            event.consume();
            confirmEnd(true);
        });
    }

    /** Used by the results screen's Main Menu button. */
    void confirmAndEnd() {
        confirmEnd(false);
    }

    /**
     * Asks once and ends the session if confirmed.
     *
     * @param quitProgram true closes UNO, false returns to the main menu
     */
    private void confirmEnd(boolean quitProgram) {
        if (closing || confirmationOpen) {
            return;
        }

        confirmationOpen = true;

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(stage);

        if (quitProgram) {
            confirmation.setTitle("Close UNO");
            confirmation.setHeaderText("Close UNO for this host?");
            confirmation.setContentText(
                    "This will end the hosted session. "
                            + "Any current game will end, and all other "
                            + "players will return to the main menu."
            );
        } else {
            confirmation.setTitle("Main Menu");
            confirmation.setHeaderText(
                    "End the hosted session and return to the main menu?"
            );
            confirmation.setContentText(
                    "All players will be disconnected from this lobby "
                            + "and returned to the main menu."
            );
        }

        boolean confirmed;

        try {
            confirmed = confirmation.showAndWait()
                    .filter(response -> response == ButtonType.OK)
                    .isPresent();
        } finally {
            confirmationOpen = false;
        }

        if (confirmed && !closing) {
            end(quitProgram);
        }
    }

    /**
     * Stops game activity and notifies clients before
     * closing their connections.
     */
    private void end(boolean quitProgram) {
        if (closing) {
            return;
        }

        closing = true;
        stopGame.run();

        hostServer.broadcast(new NetworkResponse(
                NetworkResponse.ResponseType.GAME_ENDED,
                "The host ended the session."
        ));

        // Brief delay before closing the connections.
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

    /** Stops the server, then exits the program. */
    private void stopServerAndQuit() {
        stopServer();

        Platform.exit();
        System.exit(0);
    }

    /** Stops the server and opens a fresh main menu. */
    private void stopServerAndReturnToMenu() {
        stage.setOnCloseRequest(null);
        stopServer();

        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        stage.getScene().setRoot(mainMenuView.getRoot());
    }

    /** Stops the server, logging any error instead of throwing it. */
    private void stopServer() {
        try {
            hostServer.stop();
        } catch (IOException exception) {
            System.err.println(
                    "Could not stop the server: "
                            + exception
            );
        }
    }
}
