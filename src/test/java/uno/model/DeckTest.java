package uno.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests the standard 108-card UNO deck.
 */
class DeckTest {

    /** Draws every card out of the deck. */
    private List<Card> drawAll(Deck deck) {
        List<Card> cards = new ArrayList<>();
        Card card;

        while ((card = deck.draw()) != null) {
            cards.add(card);
        }

        return cards;
    }

    /** A new deck has the standard 108 cards. */
    @Test
    void deckSize() {
        assertEquals(108, new Deck().size());
    }

    /** Drawing takes exactly one card out of the deck. */
    @Test
    void drawRemovesCard() {
        Deck deck = new Deck();

        assertNotNull(deck.draw());
        assertEquals(107, deck.size());
    }

    /** Drawing from an empty deck gives null instead of crashing. */
    @Test
    void drawFromEmpty() {
        Deck deck = new Deck();
        drawAll(deck);

        assertEquals(0, deck.size());
        assertNull(deck.draw());
    }

    /** The deck has the right number of zeros, sevens, skips and wilds. */
    @Test
    void cardCounts() {
        List<Card> cards = drawAll(new Deck());

        assertEquals(4, cards.stream().filter(c -> c.getType() == Card.Type.ZERO).count());
        assertEquals(8, cards.stream().filter(c -> c.getType() == Card.Type.SEVEN).count());
        assertEquals(8, cards.stream().filter(c -> c.getType() == Card.Type.SKIP).count());
        assertEquals(4, cards.stream().filter(c -> c.getType() == Card.Type.WILD).count());
        assertEquals(4, cards.stream().filter(c -> c.getType() == Card.Type.WILD_DRAW_FOUR).count());
    }

    /** Every card has its own unique id. */
    @Test
    void uniqueIds() {
        Set<String> ids = new HashSet<>();

        for (Card card : drawAll(new Deck())) {
            ids.add(card.getId());
        }

        assertEquals(108, ids.size());
    }

    /** Cards added back (the recycled discard pile) count in the deck again. */
    @Test
    void addCardsBack() {
        Deck deck = new Deck();
        List<Card> removed = new ArrayList<>();
        removed.add(deck.draw());
        removed.add(deck.draw());

        deck.addCards(removed);

        assertEquals(108, deck.size());
    }
}
