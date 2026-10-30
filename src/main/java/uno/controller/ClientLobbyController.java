package uno.controller;

import uno.model.Card;
import uno.view.GameView;
import uno.view.ClientLobbyView;
import uno.view.MainMenuView;
import uno.view.GameOverView;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ClientLobbyController {

    private final ClientLobbyView view;
    private final Stage stage;
    private final ClientConnection connection;
    private final String playerName;

    private volatile boolean active = true;
    private boolean matchFinished = false;
    private GameView gameView;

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

        // Closing the window disconnects and shuts the program down.
        stage.setOnCloseRequest(event -> quitProgram());

        Thread listenerThread = new Thread(this::listenForMessages);
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void listenForMessages() {
        try {
            while (active) {
                Object message = connection.receive();
                Platform.runLater(() -> handleMessage(message));
            }
        } catch (IOException | ClassNotFoundException exception) {
            // Leaving intentionally should not report a lost connection.
            if (active) {
                System.err.println("ERROR: Lost connection to the UNO host.");
                exception.printStackTrace();
                Platform.runLater(this::handleConnectionLost);
            }
        }
    }

    private void handleMessage(Object message) {
        if (!active) {
            return;
        }

        if (message instanceof NetworkResponse) {
            NetworkResponse response = (NetworkResponse) message;

            if (response.getType()
                    == NetworkResponse.ResponseType.START_GAME) {
                matchFinished = false;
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
                    == NetworkResponse.ResponseType.GAME_OVER) {

                if (response.getMessage() == null) {
                    showMessage("Game Over", "The game has ended.");
                } else {
                    showMessage("Game Over", response.getMessage());
                }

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

        } else if (message instanceof GameStateMessage) {
            if (!matchFinished) {
                handleGameStateUpdate((GameStateMessage) message);
            }

        } else if (message instanceof MatchResultsMessage) {
            handleMatchResults((MatchResultsMessage) message);

        } else {
            System.out.println("Received an unknown message format.");
        }
    }

    /** The host closed the game on purpose. */
    private void handleGameEnded(NetworkResponse response) {
        active = false;

        if (response.getMessage() == null) {
            showMessage("Game Ended", "The host ended the game.");
        } else {
            showMessage("Game Ended", response.getMessage());
        }

        returnToMenu();
    }

    private void updateLobby(NetworkResponse message) {
        view.getPlayerList().getChildren().clear();

        List<String> playerNames = message.getLobbyPlayers();
        List<String> playerTypes = message.getLobbyPlayerTypes();

        if (playerNames != null) {
            for (int i = 0; i < playerNames.size(); i++) {
                String name = playerNames.get(i);
                String description = name;

                if (name.equalsIgnoreCase(playerName)) {
                    description += " (You)";
                } else if (playerTypes != null && i < playerTypes.size()) {
                    String type = playerTypes.get(i);

                    if ("AI".equals(type)) {
                        description += " (AI)";
                    } else if ("Human".equals(type)) {
                        description += " (Human)";
                    }
                }

                Label playerLabel = new Label(
                        "Player " + (i + 1) + ": " + description
                );

                view.getPlayerList().getChildren().add(playerLabel);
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

        matchFinished = true;
        gameView = null;

        stage.getScene().setRoot(view.getRoot());
    }

    private void handleGameStart() {
        if (active) {
            if (gameView == null) {
                gameView = new GameView();

                gameView.updateGameInfo(
                        "Player",
                        0,
                        new Card(Card.Color.RED, Card.Type.ZERO),
                        "RED",
                        "Waiting for game state from host..."
                );

                gameView.showHand(Collections.emptyList());
                gameView.updatePlayerCardCounts(
                        Collections.emptyList(),
                        Collections.emptyList()
                );
                gameView.setPlayerControlsEnabled(false);

                gameView.setOnCardPlayed(this::requestPlayCard);
                gameView.getDrawCardButton().setOnAction(
                        event -> requestDrawCard()
                );

                // Leaving closes the connection. The host lets an AI
                // take over this player's cards during the match.
                gameView.getExitButton().setOnAction(
                        event -> leaveGame()
                );
            }

            stage.getScene().setRoot(gameView.getRoot());
        }
    }

    private void requestPlayCard(Card card) {
        if (active) {
            if (card != null) {
                Card.Color chosenColor = null;
                boolean validToProceed = true;

                if (card.getColor() == Card.Color.WILD) {
                    Card.Color color = gameView.chooseWildColor();

                    if (color == null) {
                        validToProceed = false;
                    } else {
                        chosenColor = color;
                    }
                }

                if (validToProceed) {
                    sendGameplayRequest(
                            PlayerAction.playCard(card.getId(), chosenColor)
                    );
                }
            }
        }
    }

    private void requestDrawCard() {
        if (active) {
            sendGameplayRequest(PlayerAction.drawCard());
        }
    }

    private void sendGameplayRequest(PlayerAction message) {
        try {
            connection.send(message);
        } catch (IOException exception) {
            System.err.println("Could not send gameplay request:");
            exception.printStackTrace();
            showError(
                    "Could not send your move to the host. "
                            + "Check your connection."
            );
        }
    }

    private void handleGameStateUpdate(GameStateMessage message) {
        if (active) {
            if (gameView == null) {
                handleGameStart();
            }

            try {
                List<String> cardIds = message.getHandCardIds();
                List<String> cardColors = message.getHandCardColors();
                List<String> cardTypes = message.getHandCardTypes();

                if (cardIds == null
                        || cardColors == null
                        || cardTypes == null
                        || cardIds.size() != cardColors.size()
                        || cardIds.size() != cardTypes.size()) {
                    throw new IllegalStateException(
                            "The host sent incomplete card information."
                    );
                }

                List<Card> hand = new ArrayList<>();

                for (int i = 0; i < cardIds.size(); i++) {
                    Card.Color color = Card.Color.valueOf(cardColors.get(i));
                    Card.Type type = Card.Type.valueOf(cardTypes.get(i));
                    hand.add(new CardWithId(cardIds.get(i), color, type));
                }

                if (message.getTopCardColor() == null
                        || message.getTopCardType() == null
                        || message.getCurrentColor() == null) {
                    throw new IllegalStateException(
                            "The host sent incomplete public game information."
                    );
                }

                Card topCard = new Card(
                        Card.Color.valueOf(message.getTopCardColor()),
                        Card.Type.valueOf(message.getTopCardType())
                );

                List<String> playerIds = message.getPlayerIds();
                List<String> playerNames = message.getPlayerNames();
                List<String> handSizes = message.getPlayerHandSizes();

                if (playerIds == null
                        || playerNames == null
                        || handSizes == null
                        || playerIds.size() != handSizes.size()
                        || playerIds.size() != playerNames.size()) {
                    throw new IllegalStateException(
                            "The host sent inconsistent player information."
                    );
                }

                int myIndex = playerIds.indexOf(message.getTargetPlayerId());

                if (myIndex < 0) {
                    throw new IllegalStateException(
                            "The host's game state did not identify this client."
                    );
                }

                List<String> opponentNames = new ArrayList<>();
                List<String> opponentHandSizes = new ArrayList<>();

                for (int i = 0; i < playerIds.size(); i++) {
                    if (i != myIndex) {
                        opponentNames.add(playerNames.get(i));
                        opponentHandSizes.add(handSizes.get(i));
                    }
                }

                gameView.updatePlayerCardCounts(
                        opponentNames,
                        opponentHandSizes
                );

                boolean myTurn =
                        message.getCurrentPlayerIndex() == myIndex;

                String turnMessage;
                int currentIndex = message.getCurrentPlayerIndex();

                if (myTurn) {
                    turnMessage = "Your Turn";
                } else if (currentIndex >= 0
                        && currentIndex < playerNames.size()) {
                    turnMessage = playerNames.get(currentIndex) + "'s Turn";
                } else {
                    turnMessage = "Waiting for another player's turn";
                }

                String lastAction = message.getLastAction();

                if (lastAction != null && !lastAction.isEmpty()) {
                    turnMessage = lastAction + "  |  " + turnMessage;
                }

                gameView.updateGameInfo(
                        message.getTargetPlayerName(),
                        0,
                        topCard,
                        message.getCurrentColor(),
                        turnMessage
                );

                gameView.showHand(hand);
                gameView.updateDrawPileCount(message.getDrawPileSize());
                gameView.setPlayerControlsEnabled(myTurn);

            } catch (RuntimeException exception) {
                System.err.println("Could not display game state:");
                exception.printStackTrace();
                showError(
                        "Could not display the game state: "
                                + exception.getMessage()
                );
            }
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
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void handleConnectionLost() {
        if (!active) {
            return;
        }

        active = false;

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("UNO");
        alert.setHeaderText("Connection Lost");
        alert.setContentText(
                "The connection to the host was lost. "
                        + "Check the IntelliJ console for details."
        );
        alert.showAndWait();

        returnToMenu();
    }

    private void leaveLobby() {
        returnToMenu();
    }

    /** Leaves a running game after the player confirms. */
    private void leaveGame() {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Leave Game");
        confirmation.setHeaderText("Leave this game?");
        confirmation.setContentText(
                "An AI will take over your cards."
        );

        confirmation.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                returnToMenu();
            }
        });
    }

    /** X button: disconnect, then shut the whole program down. */
    private void quitProgram() {
        active = false;

        try {
            connection.close();
        } catch (IOException exception) {
            System.err.println("Could not close the client connection:");
            exception.printStackTrace();
        }

        Platform.exit();
        System.exit(0);
    }

    private void returnToMenu() {
        active = false;
        stage.setOnCloseRequest(null);

        try {
            connection.close();
        } catch (IOException exception) {
            System.err.println("Could not close the client connection:");
            exception.printStackTrace();
        }

        MainMenuView mainMenuView = new MainMenuView();
        new MainMenuController(mainMenuView, stage);
        stage.getScene().setRoot(mainMenuView.getRoot());
    }

    /**
     * Preserves the card ID supplied by the host so the host
     * can identify exactly which card the client selected.
     */
    private static class CardWithId extends Card {
        private final String originalId;

        private CardWithId(String id, Card.Color color, Card.Type type) {
            super(color, type);
            this.originalId = id;
        }

        @Override
        public String getId() {
            return originalId;
        }
    }

    private void handleMatchResults(MatchResultsMessage message) {
        if (!active) {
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
                message.getWinnerType(),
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