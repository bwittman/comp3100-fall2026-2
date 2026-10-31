package uno.model;

import java.util.ArrayList;
import java.util.List;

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

    public void startGame() {
        if (players.size() < 2) {
            throw new IllegalStateException(
                    "At least two players are required to start UNO."
            );
        }

        dealStartingHands();
        startDiscardPile();
    }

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

    private Card drawFromDeck() {
        if (deck.size() == 0) {
            recycleDiscardPile();
        }

        if (deck.size() == 0) {
            return null;
        }

        return deck.draw();
    }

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

    public void skipNextPlayer() {
        nextTurn();
        nextTurn();
    }

    public void drawTwoCards() {
        drawPenaltyCards(2);
    }

    public void drawFourCards() {
        drawPenaltyCards(4);
    }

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

    public void applyCardEffect(Card card) {
        if (card == null) {
            return;
        }

        switch (card.getType()) {
            case REVERSE -> reverseDirection();
            case SKIP -> nextTurn();
            case DRAW_TWO -> {
                nextTurn();
                drawTwoCards();
            }
            case WILD_DRAW_FOUR -> {
                nextTurn();
                drawFourCards();
            }
            default -> {
                // Number cards and regular Wild cards have no turn effect.
            }
        }
    }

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