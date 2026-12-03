package uno.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds one UNO match and applies the rules: dealing, turn order,
 * drawing, playing cards and card effects.
 */
public class GameEngine {

    private final Deck deck;
    private final List<Card> discardPile;
    private final List<Player> players;
    private final RuleValidator ruleValidator;

    private Card.Color currentColor;
    private int currentPlayerIndex;
    private int turnDirection;

    public GameEngine() {
        deck = new Deck();
        discardPile = new ArrayList<>();
        players = new ArrayList<>();
        ruleValidator = new RuleValidator();

        currentPlayerIndex = 0;
        currentColor = null;
        turnDirection = 1;
    }

    /** Deals 7 cards to each player and turns over the first discard. */
    public void startGame() {
        if (players.size() < 2) {
            throw new IllegalStateException(
                    "At least two players are required to start UNO."
            );
        }

        dealStartingHands();
        startDiscardPile();
    }

    /** Players take turns in the order they are added. */
    public void addPlayer(Player player) {
        if (player == null) {
            throw new IllegalArgumentException(
                    "Player cannot be null."
            );
        }

        players.add(player);
    }

    public List<Player> getPlayers() {
        return players;
    }

    /** Deals 7 cards to every player. */
    private void dealStartingHands() {
        for (Player player : players) {
            for (int i = 0; i < 7; i++) {
                Card card = drawFromDeck();

                if (card == null) {
                    throw new IllegalStateException(
                            "The deck ran out while dealing cards."
                    );
                }

                player.addCard(card);
            }
        }
    }

    /**
     * Turns over the first discard. Action and Wild cards come after NINE
     * in Card.Type, so they are put back until a number card turns up.
     */
    private void startDiscardPile() {
        Card firstCard = drawFromDeck();

        if (firstCard == null) {
            throw new IllegalStateException(
                    "Could not draw the initial discard card."
            );
        }

        // Start with a number card rather than an action card.
        while (firstCard.getType().ordinal()
                > Card.Type.NINE.ordinal()) {

            deck.addCards(List.of(firstCard));
            firstCard = drawFromDeck();

            if (firstCard == null) {
                throw new IllegalStateException(
                        "Could not select an initial discard card."
                );
            }
        }

        discardPile.add(firstCard);
        currentColor = firstCard.getColor();
    }

    public Card getTopDiscardCard() {
        if (discardPile.isEmpty()) {
            return null;
        }

        return discardPile.get(discardPile.size() - 1);
    }

    public Player getCurrentPlayer() {
        if (players.isEmpty()) {
            return null;
        }

        return players.get(currentPlayerIndex);
    }

    /** The current player draws one card. Throws if both piles are empty. */
    public Card drawCard() {
        Player currentPlayer = getCurrentPlayer();

        if (currentPlayer == null) {
            throw new IllegalStateException(
                    "There is no current player."
            );
        }

        Card card = drawFromDeck();

        if (card == null) {
            throw new IllegalStateException(
                    "No cards are available to draw."
            );
        }

        currentPlayer.addCard(card);
        return card;
    }

    /**
     * Draws from the deck, refilling it from the discards when empty.
     * Returns null if no cards are left anywhere.
     */
    private Card drawFromDeck() {
        if (deck.size() == 0) {
            recycleDiscardPile();
        }

        if (deck.size() == 0) {
            return null;
        }

        return deck.draw();
    }

    /** Moves to the next player in the current direction. */
    public void nextTurn() {
        if (players.isEmpty()) {
            return;
        }

        currentPlayerIndex =
                (currentPlayerIndex + turnDirection + players.size())
                        % players.size();
    }

    public void reverseDirection() {
        turnDirection *= -1;
    }

    /**
     * Returns 1 for forward order or -1 for reverse order
     * through the player list.
     */
    public int getTurnDirection() {
        return turnDirection;
    }

    /** Checks a card in the current hand against the top card and active color. */
    public boolean canPlayCard(Card card) {
        Player currentPlayer = getCurrentPlayer();
        Card topCard = getTopDiscardCard();

        if (card == null
                || currentPlayer == null
                || topCard == null
                || !currentPlayer.getHand().contains(card)) {
            return false;
        }

        if (card.getType() == Card.Type.WILD_DRAW_FOUR) {
            return ruleValidator.canPlayWildDrawFour(
                    currentPlayer,
                    currentColor
            );
        }

        return ruleValidator.canPlay(
                card,
                topCard,
                currentColor
        );
    }

    /**
     * Moves a card from the current player's hand to the discard pile.
     * The card's effect is applied separately by completeTurn.
     */
    public boolean playCard(Card card) {
        if (!canPlayCard(card)) {
            return false;
        }

        Player currentPlayer = getCurrentPlayer();

        if (!currentPlayer.getHand().remove(card)) {
            return false;
        }

        discardPile.add(card);

        if (card.getColor() != Card.Color.WILD) {
            currentColor = card.getColor();
        }

        return true;
    }

    public void drawTwoCards() {
        drawPenaltyCards(2);
    }

    public void drawFourCards() {
        drawPenaltyCards(4);
    }

    /** The current player draws up to count cards, fewer if both piles run out. */
    private void drawPenaltyCards(int count) {
        int cardsDrawn = 0;
        boolean cardsAvailable = true;

        while (cardsDrawn < count && cardsAvailable) {
            Card card = drawFromDeck();

            if (card == null) {
                cardsAvailable = false;
            } else {
                Player currentPlayer = getCurrentPlayer();

                if (currentPlayer != null) {
                    currentPlayer.addCard(card);
                }

                cardsDrawn++;
            }
        }
    }

    /** Sets the active color after a Wild card. */
    public void chooseColor(Card.Color color) {
        if (color == null || color == Card.Color.WILD) {
            throw new IllegalArgumentException(
                    "Choose a valid color for the wild card."
            );
        }

        currentColor = color;
    }

    public Card.Color getCurrentColor() {
        return currentColor;
    }

    /** Shuffles every discard except the top card back into the deck. */
    private void recycleDiscardPile() {
        if (discardPile.size() <= 1) {
            return;
        }

        Card topCard = getTopDiscardCard();

        List<Card> recycledCards = new ArrayList<>(
                discardPile.subList(0, discardPile.size() - 1)
        );

        discardPile.clear();
        discardPile.add(topCard);

        deck.addCards(recycledCards);
    }

    /**
     * Applies the played card's effect and moves the turn on. Skip effects
     * call nextTurn twice; penalty cards go to the player in between.
     */
    public void completeTurn(Card card) {
        if (card == null || players.isEmpty()) {
            return;
        }

        switch (card.getType()) {
            case REVERSE -> {
                reverseDirection();

                if (players.size() == 2) {
                    // In a two-player game, Reverse acts like Skip.
                    nextTurn();
                    nextTurn();
                } else {
                    nextTurn();
                }
            }

            case SKIP -> {
                nextTurn();
                nextTurn();
            }

            case DRAW_TWO -> {
                nextTurn();
                drawTwoCards();
                nextTurn();
            }

            case WILD_DRAW_FOUR -> {
                nextTurn();
                drawFourCards();
                nextTurn();
            }

            default -> nextTurn();
        }
    }

    /** Returns the first player with no cards left, or null. */
    public Player getWinner() {
        for (Player player : players) {
            if (player.getHandSize() == 0) {
                return player;
            }
        }

        return null;
    }

    public int getDeckSize() {
        return deck.size();
    }

    public int getDiscardPileSize() {
        return discardPile.size();
    }
}
