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

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MultiplayerGameController {

    private final Stage stage;
    private final HostServer hostServer;
    private final LobbyManager lobbyManager;
    private final GameEngine gameEngine;
    private final GameView gameView;
    private final Map<String, Player> playersById = new HashMap<>();

    // AI players from the lobby are controlled by the host.
    private final Set<String> botIds = new HashSet<>();
    private final BotStrategy botStrategy = new SimpleBotStrategy();
    private final PauseTransition botDelay =
            new PauseTransition(Duration.seconds(1.2));

    private boolean gameFinished = false;

    public MultiplayerGameController(
            Stage stage,
            LobbyManager lobbyManager,
            HostServer hostServer) {

        this.stage = stage;
        this.lobbyManager = lobbyManager;
        this.hostServer = hostServer;
        this.gameEngine = new GameEngine();
        this.gameView = new GameView();

        // Take over disconnect handling from the lobby while the game runs.
        hostServer.setDisconnectHandler(this::handleClientDisconnect);

        initializePlayers();
        gameEngine.startGame();

        hostServer.setMessageHandler(this::handleClientMessage);

        // Let a bot act after the short delay finishes.
        botDelay.setOnFinished(event -> takeBotTurn());

        gameView.getExitButton().setOnAction(event ->
                showMessage(
                        "UNO",
                        "Leaving the multiplayer game is not connected yet."
                )
        );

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
     * Called on a SOCKET thread by HostServer. The game engine and the
     * JavaFX UI must only be touched on the JavaFX thread, so hand off.
     */
    private void handleClientMessage(int clientId, Object rawMessage) {
        Platform.runLater(() -> processClientMessage(clientId, rawMessage));
    }

    /** Runs on the JavaFX thread. */
    private void processClientMessage(
            int clientId,
            Object rawMessage) {

        if (gameFinished) {
            sendError(clientId, "The game has already ended.");
            return;
        }

        if (!(rawMessage instanceof NetworkMessage message)) {
            sendError(clientId, "Invalid game message.");
            return;
        }

        String playerId = "client-" + clientId;
        Player player = playersById.get(playerId);

        if (player == null) {
            sendError(clientId, "You are not a player in this game.");
            return;
        }

        if (gameEngine.getCurrentPlayer() != player) {
            sendError(clientId, "It is not your turn.");
            return;
        }

        try {
            switch (message.getType()) {
                case PLAY_CARD ->
                        playCard(
                                player,
                                message.getCardId(),
                                message.getChosenColor()
                        );

                case DRAW_CARD -> drawForCurrentPlayer();

                case CHOOSE_COLOR ->
                        chooseColorForClient(
                                player,
                                message.getChosenColor()
                        );

                default -> sendError(
                        clientId,
                        "Unsupported gameplay request."
                );
            }
        } catch (RuntimeException exception) {
            sendError(
                    clientId,
                    exception.getMessage() == null
                            ? "That action could not be completed."
                            : exception.getMessage()
            );
        }
    }

    /** Called on a SOCKET thread when a client's connection drops. */
    private void handleClientDisconnect(int clientId) {
        Platform.runLater(() -> processClientDisconnect(clientId));
    }

    /**
     * Runs on the JavaFX thread. The player who left keeps their cards,
     * but an AI plays them from now on so the game never freezes.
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
                if (chosenColorName == null
                        || chosenColorName.isBlank()) {
                    throw new IllegalArgumentException(
                            "Choose a color for your wild card."
                    );
                }

                try {
                    chosenColor = Card.Color.valueOf(
                            chosenColorName.trim().toUpperCase(Locale.ROOT)
                    );
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException(
                            "Invalid color. Choose RED, BLUE, GREEN, or YELLOW."
                    );
                }

                if (chosenColor == Card.Color.WILD) {
                    throw new IllegalArgumentException(
                            "Choose RED, BLUE, GREEN, or YELLOW."
                    );
                }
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

        if (player.getHandSize() == 0) {
            finishGame(player);
            return;
        }

        gameEngine.completeTurn(card);

        refreshHostView();
        sendInitialStates();
        scheduleBotTurnIfNeeded();
    }

    private synchronized void chooseColorForClient(
            Player player,
            String colorName) {

        if (player == null
                || gameEngine.getCurrentPlayer() != player) {
            throw new IllegalArgumentException("It is not your turn.");
        }

        // Color selection is sent together with the wild-card play.
        sendErrorForPlayer(
                player.getId(),
                "Play a wild card and choose its color to continue."
        );
    }

    private synchronized void drawForCurrentPlayer() {
        if (gameFinished) {
            return;
        }

        Player current = gameEngine.getCurrentPlayer();

        if (current == null) {
            return;
        }

        gameEngine.drawCard();

        // Current implementation: drawing ends the player's turn.
        gameEngine.nextTurn();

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

    /** Lets the current AI player take one turn (JavaFX thread). */
    private void takeBotTurn() {
        if (gameFinished) {
            return;
        }

        Player bot = gameEngine.getCurrentPlayer();

        if (bot == null || !botIds.contains(bot.getId())) {
            return;
        }

        try {
            botStrategy.takeTurn(gameEngine, bot);
        } catch (RuntimeException exception) {
            // For example: no cards are left to draw. Pass the turn
            // instead of freezing the game.
            System.err.println(
                    "Bot turn failed: " + exception.getMessage());
            gameEngine.nextTurn();
        }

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
                turnMessage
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
        List<Player> players = gameEngine.getPlayers();
        Card top = gameEngine.getTopDiscardCard();
        Player current = gameEngine.getCurrentPlayer();

        if (top == null || gameEngine.getCurrentColor() == null) {
            return;
        }

        List<String> ids = new ArrayList<>();
        List<String> names = new ArrayList<>();
        List<String> handSizes = new ArrayList<>();

        for (Player player : players) {
            ids.add(player.getId());
            names.add(player.getName());
            handSizes.add(Integer.toString(player.getHandSize()));
        }

        for (Player player : players) {
            // Only connected human clients receive their own hand.
            if (!player.getId().startsWith("client-")
                    || botIds.contains(player.getId())) {
                continue;
            }

            int clientId;

            try {
                clientId = Integer.parseInt(
                        player.getId().substring("client-".length())
                );
            } catch (NumberFormatException exception) {
                continue;
            }

            List<String> cardIds = new ArrayList<>();
            List<String> colors = new ArrayList<>();
            List<String> types = new ArrayList<>();

            for (Card card : player.getHand()) {
                cardIds.add(card.getId());
                colors.add(card.getColor().name());
                types.add(card.getType().name());
            }

            NetworkMessage state = new NetworkMessage(
                    NetworkMessage.Type.GAME_STATE_UPDATE,
                    player.getName(),
                    "Game state updated.",
                    names,
                    player.getId(),
                    null,
                    null,
                    cardIds,
                    colors,
                    types,
                    top.getId(),
                    top.getColor().name(),
                    top.getType().name(),
                    gameEngine.getCurrentColor().name(),
                    players.indexOf(current),
                    ids,
                    handSizes,
                    gameFinished,
                    null
            );

            try {
                hostServer.sendToClient(clientId, state);
            } catch (IOException exception) {
                System.err.println(
                        "Could not send game state to client "
                                + clientId + ": "
                                + exception.getMessage()
                );
            }
        }
    }

    private void finishGame(Player winner) {
        if (gameFinished) {
            return;
        }

        gameFinished = true;
        botDelay.stop();

        NetworkMessage message = new NetworkMessage(
                NetworkMessage.Type.GAME_OVER,
                winner.getName(),
                winner.getName() + " wins!",
                new ArrayList<>(),
                winner.getId(),
                null,
                null,
                new ArrayList<>(),
                new ArrayList<>(),
                new ArrayList<>(),
                null,
                null,
                null,
                gameEngine.getCurrentColor().name(),
                -1,
                new ArrayList<>(),
                new ArrayList<>(),
                true,
                winner.getId()
        );

        hostServer.broadcast(message);
        refreshHostView();

        showMessage("Game Over", winner.getName() + " wins!");
    }

    private void sendError(int clientId, String details) {
        try {
            hostServer.sendToClient(
                    clientId,
                    new NetworkMessage(
                            NetworkMessage.Type.ERROR,
                            null,
                            details
                    )
            );
        } catch (IOException exception) {
            System.err.println(
                    "Could not send error: " + exception.getMessage()
            );
        }
    }

    private void sendErrorForPlayer(
            String playerId,
            String details) {

        if (playerId == null
                || !playerId.startsWith("client-")) {
            return;
        }

        try {
            int clientId = Integer.parseInt(
                    playerId.substring("client-".length())
            );

            sendError(clientId, details);
        } catch (NumberFormatException ignored) {
            // Ignore malformed player IDs.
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