package uno.controller;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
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

/**
 * Runs a match on the host. The host's GameEngine is the only real copy
 * of the game: clients send requests, and after every change the host
 * redraws its own screen and sends each client a new state.
 */
public class MultiplayerGameController {

    private final Stage stage;
    private final HostServer hostServer;
    private final LobbyManager lobbyManager;
    private final GameEngine gameEngine;
    private final GameView gameView;
    private final TurnSounds turnSounds = new TurnSounds();
    private final Map<String, Player> playersById = new HashMap<>();
    private final HostShutdown shutdown;
    private final Runnable returnToLobbyAction;

    private final Set<String> botIds = new HashSet<>();
    private final BotStrategy botStrategy = new SimpleBotStrategy();
    private final PauseTransition botDelay =
            new PauseTransition(Duration.seconds(2.5));

    private boolean gameFinished = false;
    private boolean returnedToLobby = false;

    private String lastAction = "";

    // After drawing, only this card may be played.
    // Pressing Draw again keeps it and passes.
    private Card drawnCard = null;

    /** Creates the players, deals, and shows the first turn to everyone. */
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

        hostServer.setDisconnectHandler(this::handleClientDisconnect);

        initializePlayers();
        gameEngine.startGame();

        hostServer.setMessageHandler(this::handleClientMessage);

        botDelay.setOnFinished(event -> takeBotTurn());

        gameView.getReturnToLobbyButton().setOnAction(
                event -> confirmReturnToLobby()
        );

        shutdown.installWindowCloseHandler();

        gameView.getDrawCardButton().setOnAction(event -> {
            if (!gameFinished
                    && gameEngine.getCurrentPlayer()
                    == playersById.get("host")) {
                drawForCurrentPlayer();
            }
        });

        gameView.getRulesButton().setOnAction(
                event -> RulesDialog.show(stage)
        );

        refreshHostView();
        stage.getScene().setRoot(gameView.getRoot());
        sendInitialStates();
        scheduleBotTurnIfNeeded();
    }

    /** Runs when the host clicks one of their own cards. */
    private void playHostCard(Card card) {
        Player host = playersById.get("host");

        if (!gameFinished
                && host != null
                && gameEngine.getCurrentPlayer() == host) {
            try {
                playCard(host, card.getId(), null);
            } catch (RuntimeException exception) {
                showCannotPlayMessage(
                        exception.getMessage() == null
                                ? "That card cannot be played."
                                : exception.getMessage()
                );
            }
        }
    }

    /** Connects each card button in the host's hand to playHostCard. */
    private void attachCardHandlers(List<Card> hand) {
        List<Button> buttons = gameView.getHandButtons();

        for (int i = 0; i < buttons.size(); i++) {
            Card card = hand.get(i);
            buttons.get(i).setOnAction(event -> playHostCard(card));
        }
    }

    /**
     * Creates a Player for each lobby member. IDs are "host",
     * "client-<clientId>" or "ai-<name>"; the client ID links a
     * player to its connection.
     */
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
     * Called on a socket thread. Hands game and UI work
     * over to the JavaFX thread.
     */
    private void handleClientMessage(int clientId, Object rawMessage) {
        Platform.runLater(() -> processClientMessage(clientId, rawMessage));
    }

    /** Runs on the JavaFX thread. */
    private void processClientMessage(int clientId, Object rawMessage) {
        if (returnedToLobby) {
            return;
        }

        if (!(rawMessage instanceof PlayerAction action)) {
            sendError(clientId, "Invalid game message.");
            return;
        }

        // Someone who connects after the match began gets a clear answer.
        if (action.getType() == ActionType.JOIN_LOBBY) {
            try {
                hostServer.sendToClient(
                        clientId,
                        new NetworkResponse(
                                NetworkResponse.ResponseType.JOIN_REJECTED,
                                "The game has already started."
                        )
                );
            } catch (IOException exception) {
                System.err.println(
                        "Could not reject late joiner " + clientId + ": "
                                + exception);
            }
            return;
        }

        String playerId = "client-" + clientId;
        Player player = playersById.get(playerId);

        if (player == null) {
            sendError(clientId, "You are not a player in this game.");
            return;
        }

        // Returning to the lobby is allowed during anyone's turn,
        // including after the match has finished.
        if (action.getType() == ActionType.RETURN_TO_LOBBY) {
            returnClientToLobby(clientId, player);
            return;
        }

        if (gameFinished) {
            sendError(clientId, "The game has already ended.");
            return;
        }

        // A client waiting in the lobby cannot control the AI
        // that took over their cards.
        if (botIds.contains(playerId)) {
            sendError(
                    clientId,
                    "You have returned to the lobby. "
                            + "An AI is finishing this match."
            );
            return;
        }

        if (gameEngine.getCurrentPlayer() != player) {
            sendError(clientId, "It is not your turn.");
            return;
        }

        try {
            if (action.getType() == ActionType.PLAY_CARD) {
                playCard(
                        player,
                        action.getCardId(),
                        action.getChosenColor()
                );
            } else if (action.getType() == ActionType.DRAW_CARD) {
                drawForCurrentPlayer();
            } else {
                sendError(clientId, "Unsupported gameplay request.");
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

    /**
     * Keeps the client connected in the lobby while an AI
     * finishes their part of the current match.
     */
    private void returnClientToLobby(int clientId, Player player) {
        boolean needsTakeover =
                !gameFinished && !botIds.contains(player.getId());

        if (needsTakeover) {
            botIds.add(player.getId());
            player.setName(player.getName() + " (AI)");
        }

        // Keep the human in lobbyManager so they can participate
        // normally when the host starts the next match.
        try {
            hostServer.sendToClient(
                    clientId,
                    new NetworkResponse(
                            NetworkResponse.ResponseType.RETURN_TO_LOBBY,
                            "You returned to the lobby."
                    )
            );
        } catch (IOException exception) {
            System.err.println(
                    "Could not confirm return to lobby for client "
                            + clientId + ": "
                            + exception
            );
        }

        if (needsTakeover) {
            refreshHostView();
            sendInitialStates();
            scheduleBotTurnIfNeeded();
        }
    }

    /**
     * Lets the host end the current match and return everyone to the lobby.
     */
    private void confirmReturnToLobby() {
        if (returnedToLobby) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(stage);
        confirmation.setTitle("Return to Lobby");
        confirmation.setHeaderText(
                "End the current game and return everyone to the lobby?"
        );
        confirmation.setContentText(
                "The current match will end. Everyone will stay connected "
                        + "so you can start another game."
        );

        confirmation.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK
                    && !returnedToLobby) {

                returnedToLobby = true;
                stopGame();
                drawnCard = null;
                gameView.setPlayerControlsEnabled(false);

                returnToLobbyAction.run();
            }
        });
    }

    /** Ends the match and cancels any pending AI turn. */
    private void stopGame() {
        gameFinished = true;
        botDelay.stop();
    }

    /** Called on a socket thread when a client disconnects. */
    private void handleClientDisconnect(int clientId) {
        lobbyManager.removeHuman(clientId);

        Platform.runLater(() -> processClientDisconnect(clientId));
    }

    /**
     * An AI takes over the disconnected player's cards
     * for the remainder of the current match.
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

    /**
     * Checks and plays a card for any player (host, client or AI), then
     * applies its effect. A rule problem is thrown as an exception whose
     * message is shown to the player.
     */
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
                            + "or press Keep Card to pass."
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
                chosenColor = ColorChooser.choose(stage);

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

        if (!gameEngine.playCard(card)) {
            throw new IllegalArgumentException(
                    "That card could not be played."
            );
        }

        if (chosenColor != null) {
            gameEngine.chooseColor(chosenColor);
        }

        boolean playedDrawnCard = card == drawnCard;
        drawnCard = null;

        lastAction = CardText.played(
                player.getName(),
                card,
                chosenColor,
                playedDrawnCard
        );

        // Apply card effects before calculating the final results.
        gameEngine.completeTurn(card);

        // The player who played the card remains the winner,
        // even though completeTurn has advanced the current turn.
        if (player.getHandSize() == 0) {
            finishGame(player);
            return;
        }

        refreshHostView();
        sendInitialStates();
        scheduleBotTurnIfNeeded();
    }

    /**
     * Draw button. The first press draws a card; if it can be played, the
     * player may play it or press again (Keep Card) to pass.
     */
    private synchronized void drawForCurrentPlayer() {
        if (gameFinished) {
            return;
        }

        Player current = gameEngine.getCurrentPlayer();

        if (current == null) {
            return;
        }

        if (drawnCard != null) {
            lastAction = current.getName() + " kept the card and passed";
            drawnCard = null;
            gameEngine.nextTurn();
        } else {
            Card drawn;

            try {
                drawn = gameEngine.drawCard();
            } catch (IllegalStateException exception) {
                lastAction = current.getName()
                        + " could not draw (no cards left)";
                gameEngine.nextTurn();

                refreshHostView();
                sendInitialStates();
                scheduleBotTurnIfNeeded();
                return;
            }

            lastAction = current.getName() + " drew a card";

            if (gameEngine.canPlayCard(drawn)) {
                drawnCard = drawn;
            } else {
                gameEngine.nextTurn();
            }
        }

        refreshHostView();
        sendInitialStates();
        scheduleBotTurnIfNeeded();
    }

    /** Starts the AI delay if the next player is an AI. */
    private void scheduleBotTurnIfNeeded() {
        if (gameFinished) {
            return;
        }

        Player current = gameEngine.getCurrentPlayer();

        if (current != null && botIds.contains(current.getId())) {
            botDelay.playFromStart();
        }
    }

    /** Lets the current AI take one turn on the JavaFX thread. */
    private void takeBotTurn() {
        if (gameFinished) {
            return;
        }

        Player bot = gameEngine.getCurrentPlayer();

        if (bot == null || !botIds.contains(bot.getId())) {
            return;
        }

        // The human may have drawn a playable card before
        // returning to the lobby or disconnecting.
        if (drawnCard != null) {
            if (gameEngine.canPlayCard(drawnCard)) {
                String chosenColor = null;

                if (drawnCard.getColor() == Card.Color.WILD) {
                    chosenColor = gameEngine.getCurrentColor().name();
                }

                playCard(bot, drawnCard.getId(), chosenColor);
            } else {
                // Keep the drawn card and pass.
                drawForCurrentPlayer();
            }

            return;
        }

        lastAction = BotTurnRunner.takeTurn(
                gameEngine,
                botStrategy,
                bot
        );

        Player winner = gameEngine.getWinner();

        if (winner != null) {
            finishGame(winner);
            return;
        }

        refreshHostView();
        sendInitialStates();
        scheduleBotTurnIfNeeded();
    }

    /** Redraws the host's own game screen from the engine. */
    private void refreshHostView() {
        Player host = playersById.get("host");
        Player current = gameEngine.getCurrentPlayer();

        if (host == null) {
            throw new IllegalStateException(
                    "The host player was not found."
            );
        }

        // The banner shows only the last action.
        // The highlighted player box indicates whose turn it is.
        gameView.updateGameInfo(
                host.getName(),
                gameEngine.getTopDiscardCard(),
                gameEngine.getCurrentColor().name(),
                CardText.actionBanner(lastAction)
        );

        List<Player> players = gameEngine.getPlayers();
        List<String> playerNames = new ArrayList<>();
        List<String> handSizes = new ArrayList<>();

        for (Player player : players) {
            playerNames.add(player.getName());
            handSizes.add(Integer.toString(player.getHandSize()));
        }

        gameView.updatePlayerTurnOrder(
                playerNames,
                handSizes,
                gameFinished ? -1 : players.indexOf(current),
                players.indexOf(host),
                gameEngine.getTurnDirection()
        );

        List<String> playableCardIds =
                GameStateBuilder.getPlayableCardIds(
                        gameEngine,
                        host,
                        gameFinished,
                        drawnCard
                );

        gameView.showHand(host.getHand(), playableCardIds);
        attachCardHandlers(host.getHand());
        gameView.setKeepCardAvailable(
                drawnCard != null && !playableCardIds.isEmpty()
        );
        gameView.updateDrawPileCount(gameEngine.getDeckSize());

        gameView.setPlayerControlsEnabled(
                !gameFinished && current == host
        );
        turnSounds.update(
                gameEngine.getTopDiscardCard().getId(),
                host.getHandSize(),
                !gameFinished && current == host
        );
    }

    /**
     * Sends every client its updated state.
     * Called after every change, not only at the start.
     */
    private synchronized void sendInitialStates() {
        Map<Integer, GameStateMessage> states =
                GameStateBuilder.buildForClients(
                        gameEngine,
                        botIds,
                        gameFinished,
                        lastAction,
                        drawnCard
                );

        for (Map.Entry<Integer, GameStateMessage> entry : states.entrySet()) {
            try {
                hostServer.sendToClient(entry.getKey(), entry.getValue());
            } catch (IOException exception) {
                System.err.println(
                        "Could not send game state to client "
                                + entry.getKey() + ": "
                                + exception);
            }
        }
    }

    /** Ranks players by cards left (winner first) and shows the results to everyone. */
    private void finishGame(Player winner) {
        if (gameFinished) {
            return;
        }

        gameFinished = true;
        botDelay.stop();
        drawnCard = null;
        refreshHostView();
        sendInitialStates();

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

        hostServer.broadcast(
                new MatchResultsMessage(
                        winner.getName(),
                        networkEntries
                )
        );

        GameOverView resultsView = new GameOverView();

        resultsView.setResults(
                winner.getName(),
                viewEntries
        );

        resultsView.getMainMenuButton().setOnAction(
                event -> shutdown.confirmAndEnd()
        );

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

    /** Tells one client why its request was refused. */
    private void sendError(int clientId, String details) {
        try {
            hostServer.sendToClient(
                    clientId,
                    new NetworkResponse(
                            NetworkResponse.ResponseType.ERROR,
                            details
                    )
            );
        } catch (IOException exception) {
            System.err.println(
                    "Could not send error: " + exception);
        }
    }

    /** Tells the host why their card could not be played. */
    private void showCannotPlayMessage(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Cannot Play Card");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}
