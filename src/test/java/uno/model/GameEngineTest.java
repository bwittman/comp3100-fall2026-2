package uno.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the game engine: dealing, playing cards, turn order and card effects.
 */
class GameEngineRulesTest {

    private GameEngine engine;
    private Player first;
    private Player second;
    private Player third;

    @BeforeEach
    void startThreePlayerGame() {
        engine = new GameEngine();
        first = new Player("p1", "First");
        second = new Player("p2", "Second");
        third = new Player("p3", "Third");

        engine.addPlayer(first);
        engine.addPlayer(second);
        engine.addPlayer(third);
        engine.startGame();
    }

    /** A card of another color and another value than the top card. */
    private Card unplayableCard() {
        Card top = engine.getTopDiscardCard();
        Card.Color color = top.getColor() == Card.Color.RED
                ? Card.Color.BLUE : Card.Color.RED;
        Card.Type type = top.getType() == Card.Type.NINE
                ? Card.Type.EIGHT : Card.Type.NINE;

        return new Card(color, type);
    }

    /** A card with the same color as the current color. */
    private Card playableCard(Card.Type type) {
        return new Card(engine.getCurrentColor(), type);
    }

    /** A game cannot start with fewer than two players. */
    @Test
    void needsTwoPlayers() {
        GameEngine lonely = new GameEngine();
        lonely.addPlayer(new Player("p1", "Alone"));

        assertThrows(IllegalStateException.class, lonely::startGame);
    }

    /** Every player is dealt seven cards. */
    @Test
    void sevenCardsEach() {
        assertEquals(7, first.getHandSize());
        assertEquals(7, second.getHandSize());
        assertEquals(7, third.getHandSize());
    }

    /** The discard pile starts with a number card and the first player is up. */
    @Test
    void startsWithNumberCard() {
        Card top = engine.getTopDiscardCard();

        assertNotNull(top);
        assertTrue(top.getType().ordinal() <= Card.Type.NINE.ordinal());
        assertEquals(top.getColor(), engine.getCurrentColor());
        assertSame(first, engine.getCurrentPlayer());
    }

    /** Playing a matching card moves it from the hand to the discard pile. */
    @Test
    void playValidCard() {
        Card card = playableCard(Card.Type.ZERO);
        first.addCard(card);

        assertTrue(engine.playCard(card));

        assertSame(card, engine.getTopDiscardCard());
        assertEquals(7, first.getHandSize());
    }

    /** A card that does not match is refused and stays in the hand. */
    @Test
    void refuseInvalidCard() {
        Card card = unplayableCard();
        first.addCard(card);

        assertFalse(engine.playCard(card));

        assertEquals(8, first.getHandSize());
        assertTrue(first.getHand().contains(card));
    }

    /** A card from another player's hand cannot be played. */
    @Test
    void refuseOthersCard() {
        Card card = playableCard(Card.Type.ZERO);
        second.addCard(card);

        assertFalse(engine.playCard(card));
    }

    /** After a Wild the chosen color is used; "WILD" is not a valid choice. */
    @Test
    void chooseWildColor() {
        Card wild = new Card(Card.Color.WILD, Card.Type.WILD);
        first.addCard(wild);

        engine.playCard(wild);
        engine.chooseColor(Card.Color.GREEN);

        assertEquals(Card.Color.GREEN, engine.getCurrentColor());
        assertThrows(IllegalArgumentException.class,
                () -> engine.chooseColor(Card.Color.WILD));
    }

    /** Turns go around the table and wrap back to the first player. */
    @Test
    void turnOrder() {
        engine.nextTurn();
        assertSame(second, engine.getCurrentPlayer());

        engine.nextTurn();
        engine.nextTurn();
        assertSame(first, engine.getCurrentPlayer());
    }

    /** Reverse sends the turn the other way around. */
    @Test
    void reverseCard() {
        Card reverse = playableCard(Card.Type.REVERSE);
        first.addCard(reverse);
        engine.playCard(reverse);

        engine.completeTurn(reverse);

        assertSame(third, engine.getCurrentPlayer());
    }

    /** Skip passes over the next player. */
    @Test
    void skipCard() {
        Card skip = playableCard(Card.Type.SKIP);
        first.addCard(skip);
        engine.playCard(skip);

        engine.completeTurn(skip);

        assertSame(third, engine.getCurrentPlayer());
    }

    /** Draw 2 makes the next player draw two cards and lose their turn. */
    @Test
    void drawTwoCard() {
        Card drawTwo = playableCard(Card.Type.DRAW_TWO);
        first.addCard(drawTwo);
        engine.playCard(drawTwo);

        engine.completeTurn(drawTwo);

        assertEquals(9, second.getHandSize());
        assertSame(third, engine.getCurrentPlayer());
    }

    /** In a two-player game Reverse acts like Skip. */
    @Test
    void twoPlayerReverse() {
        GameEngine duel = new GameEngine();
        Player a = new Player("a", "A");
        Player b = new Player("b", "B");
        duel.addPlayer(a);
        duel.addPlayer(b);
        duel.startGame();

        Card reverse = new Card(duel.getCurrentColor(), Card.Type.REVERSE);
        a.addCard(reverse);
        duel.playCard(reverse);
        duel.completeTurn(reverse);

        assertSame(a, duel.getCurrentPlayer());
    }

    /** Drawing gives the current player one card from the deck. */
    @Test
    void drawAddsCard() {
        int deckBefore = engine.getDeckSize();

        engine.drawCard();

        assertEquals(8, first.getHandSize());
        assertEquals(deckBefore - 1, engine.getDeckSize());
    }

    /** When no cards are left anywhere, drawing fails with a clear error. */
    @Test
    void drawWithNoCards() {
        // Nothing has been discarded yet, so there is nothing to reshuffle.
        while (engine.getDeckSize() > 0) {
            engine.drawCard();
        }

        assertThrows(IllegalStateException.class, engine::drawCard);
    }

    /** When the deck runs out, the discard pile is reshuffled into it. */
    @Test
    void reshuffleDiscard() {
        // Play a few cards so the discard pile has something to give back.
        for (int i = 0; i < 3; i++) {
            Card card = playableCard(Card.Type.ZERO);
            engine.getCurrentPlayer().addCard(card);
            engine.playCard(card);
        }

        while (engine.getDeckSize() > 0) {
            engine.drawCard();
        }

        Card drawn = engine.drawCard();

        assertNotNull(drawn);
        assertEquals(1, engine.getDiscardPileSize());
    }

    /** Nobody wins until a player has an empty hand. */
    @Test
    void winner() {
        assertNull(engine.getWinner());

        second.getHand().clear();

        assertSame(second, engine.getWinner());
    }
}