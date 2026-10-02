package uno.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

/**
 * Control the UNO game
 * manages player, turns, draw pile, discard pile, overall state
 * doesn't handle ui, networking, and audio
 *
 */
public class GameEngine {

    private final Deck deck;
    private final List<Card> discardPile;
    private final List<Player> players;
    private final RuleValidator ruleValidator;
    private Card.Color currentColor;
    private int currentPlayerIndex;
    private int turnDirection; // (-) reverse (+) normal

    public GameEngine() {
        deck = new Deck();
        discardPile = new ArrayList<>();
        players = new ArrayList<>();
        ruleValidator = new RuleValidator();
        currentPlayerIndex = 0;
        currentColor = null;
        turnDirection = 1;
    }

    /**
     * Starts a new UNO round
     */
    public void startGame() {
        dealStartingHands();
        startDiscardPile();
    }

    /**
     * Adds a player to the game.
     *
     * @param player : the player to add
     */
    public void addPlayer(Player player) {
        players.add(player);
    }

    //return the players currently in game
    public List<Player> getPlayers() {
        return players;
    }

    /**
     * deal seven cards to each player at the start of the game.
     */
    public void dealStartingHands() {
        for (Player player : players) {
            for (int i = 0; i < 7; i++) {
                Card card = deck.draw();
                player.addCard(card);
            }
        }
    }

    /**
     * Places the first card into the discard pile.
     */
    public void startDiscardPile() {
        Card firstCard = deck.draw();
        while (firstCard != null && firstCard.getType().ordinal() > Card.Type.NINE.ordinal()) {
            deck.addCards(List.of(firstCard));
            firstCard = deck.draw();
        }
        if (firstCard == null) {
            return;
        }
        discardPile.add(firstCard);
        currentColor = firstCard.getColor();
    }

    /**
     * Returns the card currently on top of the discard pile.
     */
    public Card getTopDiscardCard() {
        if (discardPile.isEmpty()) {
            return null;
        }

        return discardPile.get(discardPile.size() - 1);
    }

    /**
     * Returns the player whose turn it currently is.
     */
    public Player getCurrentPlayer() {
        if (players.isEmpty()) {
            return null;
        }

        return players.get(currentPlayerIndex);
    }

    /**
     * Draws one card for the current player.
     *
     * @return the card that was drawn, or null if no card is available
     */
    public Card drawCard() {

        Player player = getCurrentPlayer();

        if (player == null) {
            return null;
        }

        if (deck.size() == 0) {
            recycleDiscardPile();
        }

        Card card = deck.draw();

        if (card != null) {
            player.addCard(card);
        }

        return card;
    }

    /**
     * Moves the turn to the next player.
     * we dont cover skip, reverse, draw two and wild draw four yet
     */
    public void nextTurn() {
        if (players.isEmpty()) {
            return;
        }
        currentPlayerIndex += turnDirection;
        if (currentPlayerIndex >= players.size()) {
            currentPlayerIndex = 0;
        }

        if (currentPlayerIndex < 0) {
            currentPlayerIndex = players.size() - 1;
        }
    }

    /**
     * Reverses the direction of play.
     */
    public void reverseDirection() {

        turnDirection = turnDirection * -1;
    }
    public boolean canPlayCard(Card card) {
        Player player = getCurrentPlayer();
        Card topCard = getTopDiscardCard();

        if (card == null || player == null || topCard == null) {
            return false;
        }

        if (!player.getHand().contains(card)) {
            return false;
        }

        if (card.getType() == Card.Type.WILD_DRAW_FOUR) {
            return ruleValidator.canPlayWildDrawFour(player, currentColor);
        }

        return ruleValidator.canPlay(card, topCard, currentColor);
    }

    /**
     * Attempts to play a card from the current player's hand.
     *
     * @param card the card the player wants to play
     * @return true if the card was successfully played
     */
    public boolean playCard(Card card) {
        if (!canPlayCard(card)) {
            return false;
        }

        Player player = getCurrentPlayer();
        player.removeCard(card);
        discardPile.add(card);

        if (card.getColor() != Card.Color.WILD) {
            currentColor = card.getColor();
        }

        return true;
    }

    public void skipNextPlayer() {
        nextTurn();
    }

    /**
     * Makes the next player draw two cards.
     */
    public void drawTwoCards() {
        //nextTurn();
        drawCard();
        drawCard();
    }

    /**
     * Makes the next player draw four cards.
     */
    public void drawFourCards() {
        //nextTurn();
        drawCard();
        drawCard();
        drawCard();
        drawCard();
    }

    /**
     * Sets the active color after a Wild card is played.
     *
     * @param color the color chosen by the player
     */
    public void chooseColor(Card.Color color) {

        if (color == null) {
            return;
        }

        if (color == Card.Color.WILD) {
            return;
        }

        currentColor = color;
    }

    /**
     * Returns the color currently active for rule checking.
     */
    public Card.Color getCurrentColor() {
        return currentColor;
    }

    /**
     * Rebuilds the draw pile from the discard pile when
     * the draw pile runs out of cards.
     */
    private void recycleDiscardPile() {

        if (discardPile.size() <= 1) {
            return;
        }

        Card topCard = discardPile.remove(discardPile.size() - 1);

        deck.addCards(discardPile);
        discardPile.clear();
        discardPile.add(topCard);
    }

    /**
     * Applies the special effect of a card after it has been played.
     *
     * @param card the card that was played
     */
    public void applyCardEffect(Card card) {
        if (card == null) {
            return;
        }

        switch (card.getType()) {
            case REVERSE -> {
                reverseDirection();
                if (players.size() == 2) {
                    skipNextPlayer();
                }
            }
            case SKIP -> skipNextPlayer();
            case DRAW_TWO -> {
                nextTurn();
                drawTwoCards();
            }
            case WILD_DRAW_FOUR -> {
                nextTurn();
                drawFourCards();
            }
            default -> {
                // Number cards and regular Wild cards have no extra effect here.
            }
        }
    }

    public void completeTurn(Card card) {
        if (card == null) {
            return;
        }
        applyCardEffect(card);
        nextTurn();
    }

    /**
     * Checks whether a player has won the current round.
     *
     * @return the winning player, or null if nobody has won
     */
    public Player getWinner() {
        for (Player player : players) {
            if (player.getHandSize() == 0) {
                return player;
            }
        }
        return null;
    }

    //return deck size from draw pile
    public int getDeckSize() {
        return deck.size();
    }

    //return discard pile ize
    public int getDiscardPileSize() {
        return discardPile.size();
    }


}
