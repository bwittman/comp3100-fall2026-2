package uno.controller;

import javafx.stage.Stage;
import uno.model.Card;
import uno.model.GameEngine;
import uno.model.Player;
import uno.view.GameView;
import uno.view.MainMenuView;
import javafx.scene.control.Button;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import uno.model.BotStrategy;
import uno.model.SimpleBotStrategy;
import uno.view.GameOverView;

/**
 * Handles game interaction
 * control will later connect game ui to game engine
 */
public class GameController {

    private final GameView view;
    private final Stage stage;
    private final GameEngine game;
    private final Player player;
    private final Player ai;
    private final BotStrategy botStrategy = new SimpleBotStrategy();
    private final PauseTransition aiDelay = new PauseTransition(Duration.seconds(1.2));
    private Card requiredDrawnCard; //remembers playable drawn card

    public GameController(GameView view, Stage stage) {
        this.view = view;
        this.stage = stage;

        // Create the game and its players.
        game = new GameEngine();
        player = new Player("1", "Player");
        ai = new Player("2", "AI");
        game.addPlayer(player);
        game.addPlayer(ai);
        game.startGame();

        setupButtonActions();
        refreshGameView("Your turn!");
    }

    private void setupButtonActions() {
        view.getExitButton().setOnAction(event -> exitGame());

        // Let the AI act after the short delay finishes.
        aiDelay.setOnFinished(event -> takeAiTurn());
        view.getDrawCardButton().setOnAction(event -> handleDrawCard());

    }

    private void exitGame() {
        aiDelay.stop();
        MainMenuView mainMenuView = new MainMenuView();

        new MainMenuController(mainMenuView, stage);

        stage.getScene().setRoot(mainMenuView.getRoot());
    }

    //update the GameView with current state
    private void refreshGameView(String message) {
        view.updateGameInfo(
                player.getName(),
                ai.getHandSize(),
                game.getTopDiscardCard(),
                game.getCurrentColor().name(),
                message
        );
        view.updateDrawPileCount(game.getDeckSize()); //update the stack count
        view.showHand(player.getHand());

        // Connect each button to the card at the same position.
        for (int i = 0; i < player.getHandSize(); i++) {
            Card card = player.getHand().get(i);
            Button cardButton = view.getHandButtons().get(i);

            cardButton.setOnAction(event -> handleCardClick(card));
        }
        if (game.getWinner() != null) {
            view.setPlayerControlsEnabled(false);
        } else if (game.getCurrentPlayer() == player) {
            view.setPlayerControlsEnabled(true);
        } else {
            view.setPlayerControlsEnabled(false);
        }
    }

    //plays a legal card selected by the human player
    private void handleCardClick(Card card) {
        if (game.getWinner() != null) {
            return;
        }

        if (game.getCurrentPlayer() != player) {
            refreshGameView("Wait for your turn.");
            return;
        }
        // A playable drawn card must be played before any other card.
        if (requiredDrawnCard != null && card != requiredDrawnCard) {
            refreshGameView("Play the card you just drew.");
            return;
        }
        if (!game.canPlayCard(card)) {
            refreshGameView("This card cannot be played.");
            return;
        }

        Card.Color chosenColor = null;

        // Ask for a color before moving a Wild card out of the hand.
        if (card.getColor() == Card.Color.WILD) {
            chosenColor = view.chooseWildColor();

            if (chosenColor == null) {
                return;
            }
        }

        if (!game.playCard(card)) {
            refreshGameView("This card cannot be played.");
            return;
        }
        requiredDrawnCard = null;

        if (chosenColor != null) {
            game.chooseColor(chosenColor);
        }
        // Apply the card's effect before checking whether the game ended.
        game.completeTurn(card);

        if (game.getWinner() != null) {
            showGameOver();
        } else if (game.getCurrentPlayer() == player) {
            refreshGameView("Your turn.");
        } else {
            refreshGameView("AI's turn.");
            aiDelay.playFromStart();
        }
    }

    //handles one Ai turn and schedules another if needed
    private void takeAiTurn() {
        if (game.getWinner() != null) {
            return;
        }

        if (game.getCurrentPlayer() != ai) {
            return;
        }

        // Let the bot choose and play a card, or draw.
        botStrategy.takeTurn(game, ai);

        if (game.getWinner() != null) {
           showGameOver();
        } else if (game.getCurrentPlayer() == ai) {
            // Skip, Reverse, or a draw penalty can give the AI another turn.
            refreshGameView("AI's turn.");
            aiDelay.playFromStart();
        } else {
            refreshGameView("Your turn.");
        }
    }

    /**
     * draws one card and plays it if legal
     * else, passes the turn to the AI.
     */
    private void handleDrawCard() {
        if (game.getWinner() != null) {
            return;
        }

        if (game.getCurrentPlayer() != player) {
            refreshGameView("Wait for your turn.");
            return;
        }

        // Do not draw again while a playable drawn card is waiting.
        if (requiredDrawnCard != null) {
            refreshGameView("Play the card you just drew.");
            return;
        }

        Card drawnCard = game.drawCard();

        if (drawnCard == null) {
            refreshGameView("No cards are available to draw.");
            return;
        }

        if (game.canPlayCard(drawnCard)) {
            requiredDrawnCard = drawnCard;
            refreshGameView("Play the card you just drew.");
            handleCardClick(drawnCard);
        } else {
            // Keep the unplayable card and end the player's turn.
            game.nextTurn();
            refreshGameView("You drew a card. AI's turn.");
            aiDelay.playFromStart();
        }
    }

    //opens the results screen after all final card effects finish.
    private void showGameOver() {
        Player winner = game.getWinner();

        if (winner == null) {
            return;
        }

        aiDelay.stop();

        GameOverView gameOverView = new GameOverView(
                winner.getName(),
                player.getName(),
                player.getHandSize(),
                ai.getName(),
                ai.getHandSize()
        );

        gameOverView.getMainMenuButton().setOnAction(event -> exitGame());
        stage.getScene().setRoot(gameOverView.getRoot());
    }

}
