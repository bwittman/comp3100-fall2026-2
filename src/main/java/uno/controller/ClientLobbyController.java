package uno.controller;

import uno.model.Card;
import uno.view.GameView;
import uno.view.ClientLobbyView;
import uno.view.MainMenuView;
import uno.view.GameOverView;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InvalidClassException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Runs the client side after joining: the waiting lobby, the game
 * screen and the results screen. Host messages are read on a background
 * thread and handled on the JavaFX thread.
 */
public class ClientLobbyController {

    private final ClientLobbyView view;
    private final Stage stage;
    private final ClientConnection connection;
    private final String playerName;

    private volatile boolean active = true;
    private boolean matchFinished = false;
    private boolean waitingInLobby = true;
    private boolean returnToLobbyPending = false;
    private boolean closeConfirmationOpen = false;

    private GameView gameView;
    private TurnSounds turnSounds;

    public ClientLobbyController(
            ClientLobbyView view,
            Stage stage,
            ClientConnection connection,
            String playerName) {

        this.view = view;
        this.stage = stage;
        this.connection = connection;
        this.playerName = playerName;

        view.getLeaveButton().setOnAction(event -> leaveLobby());

        stage.setOnCloseRequest(event -> {
            event.consume();
            confirmQuitProgram();
        });

        Thread listenerThread = new Thread(
                this::listenForMessages,
                "UNO-Client-Listener"
        );
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    /** Background loop that reads host messages until the connection ends. */
    private void listenForMessages() {
        try {
            while (active) {
                Object message = connection.receive();
                Platform.runLater(() -> handleMessage(message));
            }
        } catch (InvalidClassException exception) {
            // The host sent a message this build cannot read: it runs a
            // different version of UNO (changed message classes), or sent
            // a class the network filter does not allow.
            if (active) {
                System.err.println(
                        "ERROR: Incompatible message from the UNO host: "
                                + exception);
                Platform.runLater(() -> handleConnectionLost(
                        "The host is running a different version of UNO. "
                                + "Everyone must use the same build."
                ));
            }
        } catch (IOException | ClassNotFoundException exception) {
            // Leaving intentionally should not report a lost connection.
            if (active) {
                System.err.println("ERROR: Lost connection to the UNO host: "
                        + exception);
                Platform.runLater(this::handleConnectionLost);
            }
        }
    }

    /**
     * Routes one host message. Game states and results that arrive after
     * the player left the match are ignored.
     */
    private void handleMessage(Object message) {
        if (!active) {
            return;
        }

        if (message instanceof NetworkResponse response) {
            if (response.getType()
                    == NetworkResponse.ResponseType.START_GAME) {

                matchFinished = false;
                waitingInLobby = false;
                returnToLobbyPending = false;
                gameView = null;
                handleGameStart();

            } else if (response.getType()
                    == NetworkResponse.ResponseType.RETURN_TO_LOBBY) {

                showLobbyAfterMatch();

            } else if (response.getType()
                    == NetworkResponse.ResponseType.LOBBY_UPDATE) {

                updateLobby(response);

            } else if (response.getType()
                    == NetworkResponse.ResponseType.GAME_ENDED) {

                handleGameEnded(response);


            } else if (response.getType()
                    == NetworkResponse.ResponseType.ERROR
                    || response.getType()
                    == NetworkResponse.ResponseType.JOIN_REJECTED) {

                showError(response.getMessage());

            } else {
                System.out.println(
                        "Received an unhandled response type: "
                                + response.getType()
                );
            }

        } else if (message instanceof GameStateMessage state) {
            if (!matchFinished
                    && !waitingInLobby
                    && !returnToLobbyPending) {
                handleGameStateUpdate(state);
            }

        } else if (message instanceof MatchResultsMessage results) {
            if (!waitingInLobby && !returnToLobbyPending) {
                handleMatchResults(results);
            }

        } else {
            System.out.println("Received an unknown message format.");
        }
    }

    /** The host closed the game on purpose. */
    private void handleGameEnded(NetworkResponse response) {
        active = false;

        showMessage(
                "Game Ended",
                response.getMessage() == null
                        ? "The host ended the game."
                        : response.getMessage()
        );

        returnToMenu();
    }

    /** Adds (You), (Host), (AI) or (Human) after a lobby player's name. */
    private String describePlayer(String name, String type) {
        if (name.equalsIgnoreCase(playerName)) {
            return name + " (You)";
        }

        if ("Host".equals(type) || "AI".equals(type) || "Human".equals(type)) {
            return name + " (" + type + ")";
        }

        return name;
    }

    /** Rebuilds the player list and heading from a lobby update. */
    private void updateLobby(NetworkResponse message) {
        view.getPlayerList().getChildren().clear();

        List<String> playerNames = message.getLobbyPlayers();
        List<String> playerTypes = message.getLobbyPlayerTypes();

        if (playerNames != null) {
            for (int i = 0; i < playerNames.size(); i++) {
                String type = playerTypes != null && i < playerTypes.size()
                        ? playerTypes.get(i)
                        : null;

                view.addPlayerLabel(
                        new Label(describePlayer(playerNames.get(i), type))
                );
            }
        }

        if (message.getMessage() == null) {
            view.getStatusLabel().setText("Connected to host.");
        } else {
            view.getStatusLabel().setText(message.getMessage());
        }
    }

    /**
     * Returns to the waiting lobby without closing the connection.
     * The host decides when the next match starts.
     */
    private void showLobbyAfterMatch() {
        if (!active) {
            return;
        }

        waitingInLobby = true;
        returnToLobbyPending = false;
        matchFinished = true;

        if (gameView != null) {
            gameView.setPlayerControlsEnabled(false);
        }

        gameView = null;
        stage.getScene().setRoot(view.getRoot());
    }

    /** Opens the game screen. The hand and table arrive with the first game state. */
    private void handleGameStart() {
        if (!active || waitingInLobby || returnToLobbyPending) {
            return;
        }

        if (gameView == null) {
            gameView = new GameView();
            turnSounds = new TurnSounds();

            // Placeholder until the first game state arrives.
            gameView.updateGameInfo(
                    playerName,
                    new Card(Card.Color.RED, Card.Type.ZERO),
                    "RED",
                    "Starting game..."
            );

            gameView.showHand(
                    Collections.emptyList(),
                    Collections.emptyList()
            );

            gameView.setPlayerControlsEnabled(false);

            gameView.getRulesButton().setOnAction(
                    event -> RulesDialog.show(stage)
            );

            gameView.getDrawCardButton().setOnAction(
                    event -> requestDrawCard()
            );

            gameView.getReturnToLobbyButton().setOnAction(
                    event -> confirmReturnToLobby()
            );
        }

        stage.getScene().setRoot(gameView.getRoot());
    }

    /** Asks the host to play a card. The host checks the move and replies. */
    private void requestPlayCard(Card card) {
        if (!active
                || matchFinished
                || waitingInLobby
                || returnToLobbyPending
                || card == null
                || gameView == null) {
            return;
        }

        GameView currentView = gameView;
        Card.Color chosenColor = null;

        if (card.getColor() == Card.Color.WILD) {
            chosenColor = ColorChooser.choose(stage);

            if (chosenColor == null) {
                return;
            }
        }

        // The match or screen may have changed while
        // the color picker was open.
        if (active
                && !matchFinished
                && !waitingInLobby
                && !returnToLobbyPending
                && gameView == currentView) {

            sendGameplayRequest(
                    PlayerAction.playCard(card.getId(), chosenColor)
            );
        }
    }

    /** Asks the host to draw, or to keep the drawn card and pass. */
    private void requestDrawCard() {
        if (active
                && !matchFinished
                && !waitingInLobby
                && !returnToLobbyPending) {

            sendGameplayRequest(PlayerAction.drawCard());
        }
    }

    /** Sends a move and tells the player if it could not be sent. */
    private void sendGameplayRequest(PlayerAction message) {
        try {
            connection.send(message);
        } catch (IOException exception) {
            System.err.println("Could not send gameplay request: "
                    + exception);

            showError(
                    "Could not send your move to the host. "
                            + "Check your connection."
            );
        }
    }

    /** Redraws the game screen from the host's latest state. */
    private void handleGameStateUpdate(GameStateMessage message) {
        if (!active
                || matchFinished
                || waitingInLobby
                || returnToLobbyPending) {
            return;
        }

        if (gameView == null) {
            handleGameStart();
        }

        try {
            // The cards arrive with the host's IDs, so they can be
            // sent straight back when the player picks one.
            List<Card> hand = message.getHand();

            int myIndex = message.getPlayerIds()
                    .indexOf(message.getTargetPlayerId());

            if (myIndex < 0) {
                throw new IllegalStateException(
                        "The host's game state did not identify this client."
                );
            }

            int currentIndex = message.getCurrentPlayerIndex();
            boolean gameOver = message.isGameFinished();
            boolean myTurn = !gameOver && currentIndex == myIndex;

            // The highlighted player box indicates whose turn it is.
            gameView.updatePlayerTurnOrder(
                    message.getPlayerNames(),
                    message.getPlayerHandSizes(),
                    gameOver ? -1 : currentIndex,
                    myIndex,
                    message.getTurnDirection()
            );

            // Show only the last action.
            gameView.updateGameInfo(
                    message.getTargetPlayerName(),
                    message.getTopCard(),
                    message.getCurrentColor(),
                    CardText.actionBanner(message.getLastAction())
            );

            gameView.showHand(hand, message.getPlayableCardIds());
            attachCardHandlers(hand);
            gameView.updateDrawPileCount(message.getDrawPileSize());
            gameView.setKeepCardAvailable(myTurn && message.canKeepDrawnCard());
            gameView.setPlayerControlsEnabled(myTurn);
            turnSounds.update(
                    message.getTopCard().getId(), hand.size(), myTurn);

        } catch (RuntimeException exception) {
            System.err.println("Could not display game state: "
                    + exception);

            showError(
                    "Could not display the game state: "
                            + exception.getMessage()
            );
        }
    }

    /** Connects each card button in the hand to requestPlayCard. */
    private void attachCardHandlers(List<Card> hand) {
        List<Button> buttons = gameView.getHandButtons();

        for (int i = 0; i < buttons.size(); i++) {
            Card card = hand.get(i);
            buttons.get(i).setOnAction(event -> requestPlayCard(card));
        }
    }

    /** Asks before leaving an ongoing match. */
    private void confirmReturnToLobby() {
        if (!active || waitingInLobby || returnToLobbyPending) {
            return;
        }

        GameView currentView = gameView;

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(stage);
        confirmation.setTitle("Return to Lobby");
        confirmation.setHeaderText("Return to the lobby?");
        confirmation.setContentText(
                "An AI will finish this match with your cards. "
                        + "You will stay connected and can play "
                        + "again when the host starts the next match."
        );

        confirmation.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK
                    && active
                    && !waitingInLobby
                    && !returnToLobbyPending
                    && gameView == currentView) {

                requestReturnToLobby();
            }
        });
    }

    /** Requests a return and waits for the host's confirmation. */
    private void requestReturnToLobby() {
        if (!active || waitingInLobby || returnToLobbyPending) {
            return;
        }

        returnToLobbyPending = true;

        // Prevent further moves while the host processes the request.
        matchFinished = true;

        if (gameView != null) {
            gameView.setPlayerControlsEnabled(false);
            gameView.getReturnToLobbyButton().setDisable(true);
        }

        try {
            connection.send(PlayerAction.returnToLobby());
        } catch (IOException exception) {
            System.err.println(
                    "Could not send return-to-lobby request: "
                            + exception
            );

            handleConnectionLost();
        }
    }

    private void showError(String details) {
        showMessage(
                "UNO Error",
                details == null
                        ? "An unknown error occurred."
                        : details
        );
    }

    private void showMessage(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.initOwner(stage);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /** Used when the socket closes or the host stops responding. */
    private void handleConnectionLost() {
        handleConnectionLost("The connection to the host was lost.");
    }

    /**
     * Tells the player why the connection ended, then returns to the menu.
     *
     * @param reason the first sentence of the message shown to the player
     */
    private void handleConnectionLost(String reason) {
        if (!active) {
            return;
        }

        active = false;

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setTitle("UNO");
        alert.setHeaderText("Connection Lost");
        alert.setContentText(
                reason + " You will return to the main menu."
        );
        alert.showAndWait();

        returnToMenu();
    }

    /** Leave Lobby button: disconnects and returns to the main menu. */
    private void leaveLobby() {
        returnToMenu();
    }

    /** Asks before disconnecting and closing UNO. */
    private void confirmQuitProgram() {
        if (closeConfirmationOpen) {
            return;
        }

        closeConfirmationOpen = true;

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(stage);
        confirmation.setTitle("Close UNO");
        confirmation.setHeaderText("Close UNO?");

        if (active
                && !waitingInLobby
                && !matchFinished
                && !returnToLobbyPending) {

            confirmation.setContentText(
                    "You will disconnect from the host. "
                            + "An AI will take over your cards "
                            + "if the match is still running."
            );
        } else {
            confirmation.setContentText(
                    "You will leave the session and close the program."
            );
        }

        boolean confirmed;

        try {
            confirmed = confirmation.showAndWait()
                    .filter(response ->
                            response == javafx.scene.control.ButtonType.OK)
                    .isPresent();
        } finally {
            closeConfirmationOpen = false;
        }

        if (confirmed) {
            quitProgram();
        }
    }

    /** X button: disconnect, then shut the whole program down. */
    private void quitProgram() {
        active = false;

        try {
            connection.close();
        } catch (IOException exception) {
            System.err.println("Could not close the client connection: "
                    + exception);
        }

        Platform.exit();
        System.exit(0);
    }

    /** Closes the connection and opens a fresh main menu. */
    private void returnToMenu() {
        active = false;
        stage.setOnCloseRequest(null);

        try {
            connection.close();
        } catch (IOException exception) {
            System.err.println("Could not close the client connection: "
                    + exception);
        }

        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        stage.getScene().setRoot(mainMenuView.getRoot());
    }

    /** Shows the results the host sent at the end of the match. */
    private void handleMatchResults(MatchResultsMessage message) {
        if (!active || waitingInLobby || returnToLobbyPending) {
            return;
        }

        matchFinished = true;

        if (gameView != null) {
            gameView.setPlayerControlsEnabled(false);
        }

        List<GameOverView.ResultEntry> entries = new ArrayList<>();

        for (MatchResultsMessage.Entry entry : message.getEntries()) {
            entries.add(
                    new GameOverView.ResultEntry(
                            entry.getRank(),
                            entry.getPlayerName(),
                            entry.getType(),
                            entry.getCardsLeft()
                    )
            );
        }

        GameOverView resultsView = new GameOverView();

        resultsView.setResults(
                message.getWinnerName(),
                entries
        );

        resultsView.getMainMenuButton().setOnAction(
                event -> returnToMenu()
        );

        resultsView.getReturnToLobbyButton().setOnAction(
                event -> showLobbyAfterMatch()
        );

        stage.getScene().setRoot(resultsView.getRoot());
    }
}
