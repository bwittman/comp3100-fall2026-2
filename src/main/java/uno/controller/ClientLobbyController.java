package uno.controller;

import uno.model.Card;
import uno.view.GameView;
import uno.view.ClientLobbyView;
import uno.view.MainMenuView;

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

    private volatile boolean active = true;
    private GameView gameView;

    public ClientLobbyController(
            ClientLobbyView view,
            Stage stage,
            ClientConnection connection) {

        this.view = view;
        this.stage = stage;
        this.connection = connection;

        view.getLeaveButton().setOnAction(event -> leaveLobby());

        Thread listenerThread = new Thread(this::listenForMessages);
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void listenForMessages() {
        try {
            while (active) {
                NetworkMessage message = connection.receive();
                Platform.runLater(() -> handleMessage(message));
            }
        } catch (IOException | ClassNotFoundException exception) {
            System.err.println("ERROR: Lost connection to the UNO host.");
            exception.printStackTrace();

            if (active) {
                Platform.runLater(this::handleConnectionLost);
            }
        }
    }

    private void handleMessage(NetworkMessage message) {
        if (!active) {
            return;
        }

        switch (message.getType()) {
            case START_GAME -> handleGameStart();
            case LOBBY_UPDATE -> updateLobby(message);
            case GAME_STATE_UPDATE -> handleGameStateUpdate(message);

            case GAME_OVER -> showMessage(
                    "Game Over",
                    message.getDetails() == null
                            ? "The game has ended."
                            : message.getDetails()
            );

            case ERROR, JOIN_REJECTED ->
                    showError(message.getDetails());

            default -> System.out.println(
                    "Received an unhandled message: " + message.getType()
            );
        }
    }

    private void updateLobby(NetworkMessage message) {
        view.getPlayerList().getChildren().clear();

        List<String> playerNames = message.getPlayerNames();

        if (playerNames != null) {
            int playerNumber = 1;

            for (String playerName : playerNames) {
                Label playerLabel = new Label(
                        "Player " + playerNumber + ": " + playerName
                );

                view.getPlayerList().getChildren().add(playerLabel);
                playerNumber++;
            }
        }

        view.getStatusLabel().setText(
                message.getDetails() == null
                        ? "Connected to host."
                        : message.getDetails()
        );
    }

    private void handleGameStart() {
        if (!active) {
            return;
        }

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

            // Send a play request when the client clicks a card.
            gameView.setOnCardPlayed(this::requestPlayCard);

            // Send a draw request when the client clicks Draw.
            gameView.getDrawCardButton().setOnAction(
                    event -> requestDrawCard()
            );

            // Leaving closes the connection; the host then lets an AI
            // take over this player's cards.
            gameView.getExitButton().setOnAction(event -> leaveGame());
        }

        stage.getScene().setRoot(gameView.getRoot());
    }


    private void requestPlayCard(Card card) {
        if (!active || card == null) {
            return;
        }

        String chosenColor = null;

        if (card.getColor() == Card.Color.WILD) {
            Card.Color color = gameView.chooseWildColor();

            // The player cancelled the dialog.
            if (color == null) {
                return;
            }

            chosenColor = color.name();
        }

        sendGameplayRequest(
                new NetworkMessage(
                        NetworkMessage.Type.PLAY_CARD,
                        null,
                        "Play card",
                        Collections.emptyList(),
                        null,
                        card.getId(),
                        chosenColor,
                        Collections.emptyList(),
                        Collections.emptyList(),
                        Collections.emptyList(),
                        null,
                        null,
                        null,
                        null,
                        -1,
                        Collections.emptyList(),
                        Collections.emptyList(),
                        false,
                        null
                )
        );
    }

    private void requestDrawCard() {
        if (!active) {
            return;
        }

        sendGameplayRequest(
                new NetworkMessage(
                        NetworkMessage.Type.DRAW_CARD,
                        null,
                        "Draw card"
                )
        );
    }

    private void sendGameplayRequest(NetworkMessage message) {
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

    private void handleGameStateUpdate(NetworkMessage message) {
        if (!active) {
            return;
        }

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
                    || playerIds.size() != playerNames.size()
                    || playerIds.size() != handSizes.size()) {

                throw new IllegalStateException(
                        "The host sent inconsistent player information."
                );
            }

            int myIndex = playerIds.indexOf(message.getPlayerId());

            if (myIndex < 0) {
                throw new IllegalStateException(
                        "The host's game state did not identify this client."
                );
            }

            List<String> opponentNames = new ArrayList<>();
            List<String> opponentHandSizes = new ArrayList<>();

            for (int i = 0; i < playerIds.size(); i++) {
                if (i == myIndex) {
                    continue;
                }

                opponentNames.add(playerNames.get(i));
                opponentHandSizes.add(handSizes.get(i));
            }

            gameView.updatePlayerCardCounts(
                    opponentNames,
                    opponentHandSizes
            );

            boolean myTurn =
                    message.getCurrentPlayerIndex() == myIndex;

            String turnMessage = myTurn
                    ? "Your Turn"
                    : "Waiting for another player's turn";

            gameView.updateGameInfo(
                    message.getPlayerName(),
                    0,
                    topCard,
                    message.getCurrentColor(),
                    turnMessage
            );

            gameView.showHand(hand);
            gameView.updateDrawPileCount(0);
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
                "An AI will take over your cards.");

        confirmation.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                returnToMenu();
            }
        });
    }

    private void returnToMenu() {
        active = false;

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
}