package uno.controller;

import uno.model.BotStrategy;
import uno.model.Card;
import uno.model.GameEngine;
import uno.model.Player;

/**
 * Lets an AI player take its turn and reports what it did.
 */
final class BotTurnRunner {

    private BotTurnRunner() {
    }

    /**
     * Runs one AI turn. If the strategy fails, the turn is passed
     * instead of freezing the game.
     *
     * @return a short description such as "Bot 1 played: 7 - Blue"
     */
    static String takeTurn(
            GameEngine gameEngine,
            BotStrategy strategy,
            Player bot) {

        Card topBefore = gameEngine.getTopDiscardCard();
        int handBefore = bot.getHandSize();
        String botName = bot.getName();

        try {
            strategy.takeTurn(gameEngine, bot);
        } catch (RuntimeException exception) {
            System.err.println(
                    "Bot turn failed: " + exception.getMessage());
            gameEngine.nextTurn();
        }

        Card topAfter = gameEngine.getTopDiscardCard();

        if (topAfter != topBefore) {
            // An unchanged hand size means the bot drew and then played.
            boolean drawnFirst = bot.getHandSize() == handBefore;

            return CardText.played(
                    botName,
                    topAfter,
                    gameEngine.getCurrentColor(),
                    drawnFirst
            );
        }

        if (bot.getHandSize() > handBefore) {
            return botName + " drew a card";
        }

        return botName + " passed";
    }
}