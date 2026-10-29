package uno.controller;

import org.junit.jupiter.api.Test;
import uno.model.Card;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests the short texts shown on the game screens (last action, status line)
 * and the reading of a Wild card color sent by a client.
 */
class CardTextTest {

    /** A number card is shown as value and color, e.g. "7 - Blue". */
    @Test
    void numberCardText() {
        Card card = new Card(Card.Color.BLUE, Card.Type.SEVEN);

        assertEquals("7 - Blue", CardText.describe(card, null));
    }

    /** Action cards are shown by name, e.g. "Draw 2 - Red". */
    @Test
    void actionCardText() {
        assertEquals("Draw 2 - Red",
                CardText.describe(new Card(Card.Color.RED, Card.Type.DRAW_TWO), null));
        assertEquals("Skip - Yellow",
                CardText.describe(new Card(Card.Color.YELLOW, Card.Type.SKIP), null));
        assertEquals("Reverse - Green",
                CardText.describe(new Card(Card.Color.GREEN, Card.Type.REVERSE), null));
    }

    /** A Wild card shows the color the player picked. */
    @Test
    void wildShowsChosenColor() {
        Card wild = new Card(Card.Color.WILD, Card.Type.WILD);

        assertEquals("Wild - Green", CardText.describe(wild, Card.Color.GREEN));
    }

    /** A Wild card with no color picked yet shows only "Wild". */
    @Test
    void wildWithoutColor() {
        Card wild = new Card(Card.Color.WILD, Card.Type.WILD);

        assertEquals("Wild", CardText.describe(wild, null));
    }

    /** A Wild Draw 4 shows its name and the picked color. */
    @Test
    void wildDrawFourText() {
        Card card = new Card(Card.Color.WILD, Card.Type.WILD_DRAW_FOUR);

        assertEquals("Wild Draw 4 - Red", CardText.describe(card, Card.Color.RED));
    }

    /** The status line puts the last action in front of the turn text. */
    @Test
    void statusLineWithAction() {
        assertEquals("Ahmed played 7 - Blue  |  Your Turn",
                CardText.withLastAction("Ahmed played 7 - Blue", "Your Turn"));
    }

    /** With no last action, the status line is only the turn text. */
    @Test
    void statusLineWithoutAction() {
        assertEquals("Your Turn", CardText.withLastAction(null, "Your Turn"));
        assertEquals("Your Turn", CardText.withLastAction("", "Your Turn"));
    }

    /** A color sent by a client is read ignoring case and extra spaces. */
    @Test
    void parseColor() {
        assertEquals(Card.Color.BLUE, CardText.parseWildColor("blue"));
        assertEquals(Card.Color.YELLOW, CardText.parseWildColor("  Yellow "));
    }

    /** A missing color is rejected with a clear message. */
    @Test
    void parseMissingColor() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> CardText.parseWildColor(null));

        assertEquals("Choose a color for your wild card.", error.getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> CardText.parseWildColor("   "));
    }

    /** Words that are not a real color, and "WILD" itself, are rejected. */
    @Test
    void parseBadColor() {
        assertThrows(IllegalArgumentException.class,
                () -> CardText.parseWildColor("purple"));
        assertThrows(IllegalArgumentException.class,
                () -> CardText.parseWildColor("WILD"));
    }
}