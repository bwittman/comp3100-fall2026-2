package uno.model;

/**
 * Handles the AI player's turn using a simple strategy.
 *
 * <p>The bot plays the first legal card or draws if none is available.
 * When playing a Wild card, it chooses the most common color in its hand.
 */
public class SimpleBotStrategy implements BotStrategy {

    /** Plays the first legal card, or draws one and plays it if it fits. */
    @Override
    public void takeTurn(GameEngine game, Player bot) {
        // Only act during the bot's turn in an active game.
        if (bot == null || game.getCurrentPlayer() != bot
                || game.getTopDiscardCard() == null
                || game.getWinner() != null) {
            return;
        }

        // Find the first legal card in the bot's hand.
        Card selectedCard = null;
        int cardIndex = 0;

        while (cardIndex < bot.getHand().size() && selectedCard == null) {
            Card card = bot.getHand().get(cardIndex);

            if (game.canPlayCard(card)) {
                selectedCard = card;
            }

            cardIndex++;
        }

        // Draw one card if the bot cannot play from its hand.
        if (selectedCard == null) {
            selectedCard = game.drawCard();
        }

        // Play the selected card, including a drawn card if it is legal.
        if (selectedCard != null && game.playCard(selectedCard)) {
            if (selectedCard.getColor() == Card.Color.WILD) {
                game.chooseColor(chooseBestColor(bot));
            }
            game.completeTurn(selectedCard);
        } else {
            // Pass the turn if the drawn card cannot be played.
            game.nextTurn();
        }
    }

    /**
     * Chooses the most common color remaining in the bot's hand.
     * Defaults to red if the hand is empty or contains only Wild cards.
     */
    private Card.Color chooseBestColor(Player bot) {
        int[] counts = new int[Card.Color.values().length];

        // Count each color without including Wild cards.
        for (Card card : bot.getHand()) {
            if (card.getColor() != Card.Color.WILD) {
                counts[card.getColor().ordinal()]++;
            }
        }

        // Keep the first color in enum order when counts are tied.
        Card.Color bestColor = Card.Color.RED;
        for (Card.Color color : Card.Color.values()) {
            if (color != Card.Color.WILD
                    && counts[color.ordinal()] > counts[bestColor.ordinal()]) {
                bestColor = color;
            }
        }

        return bestColor;
    }
}
