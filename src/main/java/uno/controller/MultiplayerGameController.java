package uno.controller;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import javafx.util.Duration;
import uno.model.BotStrategy;
import uno.model.Card;
import uno.model.GameEngine;
import uno.model.Player;
import uno.model.SimpleBotStrategy;
import uno.view.GameView;
import uno.view.GameOverView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MultiplayerGameController {

    private final Stage stage;
    private final HostServer hostServer;
    private final LobbyManager lobbyManager;
    private final GameEngine gameEngine;
    private final GameView gameView;
    private final Map<String, Player> playersById = new HashMap<>();
    private final HostShutdown shutdown;
    private final Runnable returnToLobbyAction;

    // AI players from the lobby are controlled by the host.
    private final Set<String> botIds = new HashSet<>();
    private final BotStrategy botStrategy = new SimpleBotStrategy();
    private final PauseTransition botDelay =
            new PauseTransition(Duration.seconds(2.5));

    private boolean gameFinished = false;
    private boolean returnedToLobby = false;

    // What just happened, e.g. "Hussein played 7 - Blue".
    private String lastAction = "";

    // The card the current player just drew and may still play.
    // While set, only this card can be played; Draw again passes.
    private Card drawnCard = null;

    public MultiplayerGameController(
            Stage stage,
            LobbyManager lobbyManager,
            HostServer hostServer,
            Runnable returnToLobbyAction) {

        this.stage = stage;
        this.lobbyManager = lobbyManager;
        this.hostServer = hostServer;
        this.returnToLobbyAction = returnToLobbyAction;
        this.gameEngine = new GameEngine();
        this.gameView = new GameView();
        this.shutdown = new HostShutdown(stage, hostServer, this::stopGame);

        // Take over disconnect handling while the game runs.
        hostServer.setDisconnectHandler(this::handleClientDisconnect);

        initializePlayers();
        gameEngine.startGame();

        hostServer.setMessageHandler(this::handleClientMessage);

        botDelay.setOnFinished(event -> takeBotTurn());

        // Exit Game and the window X button end the game for everyone.
        gameView.getExitButton().setOnAction(
                event -> shutdown.confirmAndEnd());
        shutdown.installWindowCloseHandler();

        gameView.getDrawCardButton().setOnAction(event -> {
            if (!gameFinished
                    && gameEngine.getCurrentPlayer()
                    == playersById.get("host")) {
                drawForCurrentPlayer();
            }
        });

        // Connect the host's hand-card buttons to the game engine.
        gameView.setOnCardPlayed(card -> {
            Player host = playersById.get("host");

            if (!gameFinished
                    && host != null
                    && gameEngine.getCurrentPlayer() == host) {
                try {
                    playCard(host, card.getId(), null);
                } catch (RuntimeException exception) {
                    showMessage(
                            "Cannot Play Card",
                            exception.getMessage() == null
                                    ? "That card cannot be played."
                                    : exception.getMessage()
                    );
                }
            }
        });

        refreshHostView();
        stage.getScene().setRoot(gameView.getRoot());
        sendInitialStates();
        scheduleBotTurnIfNeeded();
    }

    private void initializePlayers() {
        for (LobbyPlayer lobbyPlayer : lobbyManager.getPlayers()) {
            String playerId;

            switch (lobbyPlayer.getType()) {
                case HOST -> playerId = "host";
                case HUMAN -> playerId =
                        "client-" + lobbyPlayer.getClientId();
                case AI -> {
                    playerId = "ai-" + lobbyPlayer.getName();
                    botIds.add(playerId);
                }
                default -> throw new IllegalStateException(
                        "Unknown lobby player type."
                );
            }

            Player player = new Player(
                    playerId,
                    lobbyPlayer.getName()
            );

            gameEngine.addPlayer(player);
            playersById.put(playerId, player);
        }
    }

    /**
     * Called on a socket thread. Game engine and UI work is handed
     * over to the JavaFX thread.
     */
    private void handleClientMessage(int clientId, Object rawMessage) {
        Platform.runLater(() -> processClientMessage(clientId, rawMessage));
    }

    /** Runs on the JavaFX thread. */
    private void processClientMessage(int clientId, Object rawMessage) {
        // Ignore work queued for this match after returning to the lobby.
        if (returnedToLobby) {
            return;
        }

        if (gameFinished) {
            sendError(clientId, "The game has already ended.");
        } else {
            if (rawMessage instanceof PlayerAction) {
                PlayerAction action = (PlayerAction) rawMessage;
                String playerId = "client-" + clientId;
                Player player = playersById.get(playerId);

                if (player == null) {
                    sendError(clientId, "You are not a player in this game.");
                } else {
                    if (gameEngine.getCurrentPlayer() != player) {
                        sendError(clientId, "It is not your turn.");
                    } else {
                        try {
                            if (action.getType() == ActionType.PLAY_CARD) {
                                playCard(
                                        player,
                                        action.getCardId(),
                                        action.getChosenColor()
                                );
                            } else {
                                if (action.getType() == ActionType.DRAW_CARD) {
                                    drawForCurrentPlayer();
                                } else {
                                    sendError(
                                            clientId,
                                            "Unsupported gameplay request."
                                    );
                                }
                            }
                        } catch (RuntimeException exception) {
                            if (exception.getMessage() == null) {
                                sendError(
                                        clientId,
                                        "That action could not be completed."
                                );
                            } else {
                                sendError(clientId, exception.getMessage());
                            }
                        }
                    }
                }
            } else {
                sendError(clientId, "Invalid game message.");
            }
        }
    }

    /** Stops everything that could still change the game. */
    private void stopGame() {
        gameFinished = true;
        botDelay.stop();
    }

    /** Called on a socket thread when a client's connection drops. */
    private void handleClientDisconnect(int clientId) {
        // Remove them from the next lobby, even if the match has ended.
        lobbyManager.removeHuman(clientId);

        Platform.runLater(() -> processClientDisconnect(clientId));
    }

    /**
     * The player who left keeps their cards in the current match,
     * but an AI plays them so the game never freezes.
     */
    private void processClientDisconnect(int clientId) {
        if (gameFinished) {
            return;
        }

        String playerId = "client-" + clientId;
        Player player = playersById.get(playerId);

        if (player == null || botIds.contains(playerId)) {
            return;
        }

        System.out.println(
                player.getName() + " disconnected. An AI takes over.");

        botIds.add(playerId);
        player.setName(player.getName() + " (AI)");

        refreshHostView();
        sendInitialStates();
        scheduleBotTurnIfNeeded();
    }

    private synchronized void playCard(
            Player player,
            String cardId,
            String chosenColorName) {

        if (gameFinished) {
            throw new IllegalStateException("The game has ended.");
        }

        if (player == null
                || gameEngine.getCurrentPlayer() != player) {
            throw new IllegalArgumentException("It is not your turn.");
        }

        if (cardId == null) {
            throw new IllegalArgumentException("No card was selected.");
        }

        Card card = player.getHand().stream()
                .filter(candidate -> candidate.getId().equals(cardId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "That card is not in your hand."
                ));

        if (drawnCard != null && card != drawnCard) {
            throw new IllegalArgumentException(
                    "You can only play the card you just drew, "
                            + "or press Draw to pass."
            );
        }

        if (!gameEngine.canPlayCard(card)) {
            throw new IllegalArgumentException(
                    "That card cannot be played now."
            );
        }

        Card.Color chosenColor = null;

        if (card.getColor() == Card.Color.WILD) {
            if (player == playersById.get("host")) {
                chosenColor = gameView.chooseWildColor();

                if (chosenColor == null
                        || chosenColor == Card.Color.WILD) {
                    return;
                }
            } else {
                chosenColor = CardText.parseWildColor(chosenColorName);
            }
        } else if (chosenColorName != null) {
            throw new IllegalArgumentException(
                    "A color can only be selected for a Wild card."
            );
        }

        // Only change the game after validating the card and color.
        if (!gameEngine.playCard(card)) {
            throw new IllegalArgumentException(
                    "That card could not be played."
            );
        }

        if (chosenColor != null) {
            gameEngine.chooseColor(chosenColor);
        }

        boolean playedDrawnCard = (card == drawnCard);
        drawnCard = null;

        lastAction = player.getName()
                + (playedDrawnCard ? " drew and played " : " played ")
                + CardText.describe(card, chosenColor);

        if (player.getHandSize() == 0) {
            finishGame(player);
            return;
        }

        gameEngine.completeTurn(card);

        refreshHostView();
        sendInitialStates();
        scheduleBotTurnIfNeeded();
    }

    private synchronized void drawForCurrentPlayer() {
        if (gameFinished) {
            return;
        }

        Player current = gameEngine.getCurrentPlayer();

        if (current == null) {
            return;
        }

        if (drawnCard != null) {
            // Drawing again keeps the card and passes the turn.
            lastAction = current.getName() + " kept the card and passed";
            drawnCard = null;
            gameEngine.nextTurn();
        } else {
            Card drawn;

            try {
                drawn = gameEngine.drawCard();
            } catch (IllegalStateException exception) {
                // No cards are left anywhere: pass instead of crashing.
                lastAction = current.getName()
                        + " could not draw (no cards left)";
                gameEngine.nextTurn();

                refreshHostView();
                sendInitialStates();
                scheduleBotTurnIfNeeded();
                return;
            }

            if (gameEngine.canPlayCard(drawn)) {
                // The player may still play the newly drawn card.
                drawnCard = drawn;
                lastAction = current.getName()
                        + " drew a card and may play it";
            } else {
                lastAction = current.getName() + " drew a card";
                gameEngine.nextTurn();
            }
        }

        refreshHostView();
        sendInitialStates();
        scheduleBotTurnIfNeeded();
    }

    /** Starts the bot delay timer if the current player is an AI. */
    private void scheduleBotTurnIfNeeded() {
        if (gameFinished) {
            return;
        }

        Player current = gameEngine.getCurrentPlayer();

        if (current != null && botIds.contains(current.getId())) {
            botDelay.playFromStart();
        }
    }

    /** Lets the current AI player take one turn on the JavaFX thread. */
    private void takeBotTurn() {
        if (gameFinished) {
            return;
        }

        Player bot = gameEngine.getCurrentPlayer();

        if (bot == null || !botIds.contains(bot.getId())) {
            return;
        }

        // A player left while holding a drawn card: the AI starts fresh.
        drawnCard = null;

        lastAction = BotTurnRunner.takeTurn(gameEngine, botStrategy, bot);

        Player winner = gameEngine.getWinner();

        if (winner != null) {
            finishGame(winner);
            return;
        }

        refreshHostView();
        sendInitialStates();

        // Skip, Reverse or a draw penalty can give another bot a turn.
        scheduleBotTurnIfNeeded();
    }

    private void refreshHostView() {
        Player host = playersById.get("host");
        Player current = gameEngine.getCurrentPlayer();

        if (host == null) {
            throw new IllegalStateException(
                    "The host player was not found."
            );
        }

        String turnMessage = gameFinished
                ? "Game Over"
                : current == null
                ? "Waiting for players"
                : current == host
                ? "Your Turn"
                : current.getName() + "'s Turn";

        gameView.updateGameInfo(
                host.getName(),
                0,
                gameEngine.getTopDiscardCard(),
                gameEngine.getCurrentColor().name(),
                CardText.withLastAction(lastAction, turnMessage)
        );

        List<String> playerNames = new ArrayList<>();
        List<String> handSizes = new ArrayList<>();

        for (Player player : gameEngine.getPlayers()) {
            if (player == host) {
                continue;
            }

            playerNames.add(player.getName());
            handSizes.add(Integer.toString(player.getHandSize()));
        }

        gameView.updatePlayerCardCounts(
                playerNames,
                handSizes
        );

        gameView.showHand(host.getHand());
        gameView.updateDrawPileCount(gameEngine.getDeckSize());

        gameView.setPlayerControlsEnabled(
                !gameFinished && current == host
        );
    }

    private synchronized void sendInitialStates() {
        Map<Integer, GameStateMessage> states =
                GameStateBuilder.buildForClients(
                        gameEngine, botIds, gameFinished, lastAction);

        for (Map.Entry<Integer, GameStateMessage> entry : states.entrySet()) {
            try {
                hostServer.sendToClient(entry.getKey(), entry.getValue());
            } catch (IOException exception) {
                System.err.println(
                        "Could not send game state to client "
                                + entry.getKey() + ": "
                                + exception.getMessage());
            }
        }
    }

    private void finishGame(Player winner) {
        if (gameFinished) {
            return;
        }

        gameFinished = true;
        botDelay.stop();
        drawnCard = null;

        // Winner first, then remaining players by fewest cards left.
        List<Player> rankedPlayers =
                new ArrayList<>(gameEngine.getPlayers());

        rankedPlayers.remove(winner);
        rankedPlayers.sort(
                java.util.Comparator.comparingInt(Player::getHandSize)
        );
        rankedPlayers.add(0, winner);

        List<MatchResultsMessage.Entry> networkEntries =
                new ArrayList<>();

        List<GameOverView.ResultEntry> viewEntries =
                new ArrayList<>();

        for (int i = 0; i < rankedPlayers.size(); i++) {
            Player player = rankedPlayers.get(i);

            String type = botIds.contains(player.getId())
                    ? "AI"
                    : "Human";

            networkEntries.add(
                    new MatchResultsMessage.Entry(
                            i + 1,
                            player.getName(),
                            type,
                            player.getHandSize()
                    )
            );

            viewEntries.add(
                    new GameOverView.ResultEntry(
                            i + 1,
                            player.getName(),
                            type,
                            player.getHandSize()
                    )
            );
        }

        String winnerType = botIds.contains(winner.getId())
                ? "AI"
                : "Human";

        // Send the same final results to every connected client.
        hostServer.broadcast(
                new MatchResultsMessage(
                        winner.getName(),
                        winnerType,
                        networkEntries
                )
        );

        // Display the results on the host's screen.
        GameOverView resultsView = new GameOverView();

        resultsView.setResults(
                winner.getName(),
                winnerType,
                viewEntries
        );

        // Reuse the existing shutdown flow to close the server safely.
        resultsView.getMainMenuButton().setOnAction(
                event -> shutdown.confirmAndEnd()
        );

        // Keep the server open and restore the existing lobby.
        resultsView.getReturnToLobbyButton().setOnAction(event -> {
            if (returnedToLobby) {
                return;
            }

            returnedToLobby = true;
            botDelay.stop();
            returnToLobbyAction.run();
        });

        stage.getScene().setRoot(resultsView.getRoot());
    }

    private void sendError(int clientId, String details) {
        try {
            hostServer.sendToClient(
                    clientId,
                    new NetworkResponse(
                            NetworkResponse.ResponseType.ERROR,
                            details,
                            null,
                            null
                    )
            );
        } catch (IOException exception) {
            System.err.println(
                    "Could not send error: " + exception.getMessage());
        }
    }

    private void showMessage(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}