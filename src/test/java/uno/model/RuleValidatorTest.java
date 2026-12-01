package uno.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the basic UNO rule: which cards may be played on the top card.
 */
class RuleValidatorTest {

    private final RuleValidator rules = new RuleValidator();

    /** A card with the current color can be played. */
    @Test
    void sameColor() {
        Card top = new Card(Card.Color.RED, Card.Type.FIVE);
        Card card = new Card(Card.Color.RED, Card.Type.NINE);

        assertTrue(rules.canPlay(card, top, Card.Color.RED));
    }

    /** A card with the same value can be played on another color. */
    @Test
    void sameValue() {
        Card top = new Card(Card.Color.RED, Card.Type.FIVE);
        Card card = new Card(Card.Color.BLUE, Card.Type.FIVE);

        assertTrue(rules.canPlay(card, top, Card.Color.RED));
    }

    /** A card matching neither color nor value cannot be played. */
    @Test
    void noMatch() {
        Card top = new Card(Card.Color.RED, Card.Type.FIVE);
        Card card = new Card(Card.Color.BLUE, Card.Type.NINE);

        assertFalse(rules.canPlay(card, top, Card.Color.RED));
    }

    /** A Wild card can always be played. */
    @Test
    void wildAlwaysPlayable() {
        Card top = new Card(Card.Color.RED, Card.Type.FIVE);
        Card wild = new Card(Card.Color.WILD, Card.Type.WILD);

        assertTrue(rules.canPlay(wild, top, Card.Color.RED));
    }

    /** After a Wild, only the color that was picked can be played. */
    @Test
    void colorAfterWild() {
        // A Wild card is on top and GREEN was chosen.
        Card top = new Card(Card.Color.WILD, Card.Type.WILD);

        assertTrue(rules.canPlay(
                new Card(Card.Color.GREEN, Card.Type.TWO), top, Card.Color.GREEN));
        assertFalse(rules.canPlay(
                new Card(Card.Color.RED, Card.Type.TWO), top, Card.Color.GREEN));
    }

    /** Wild Draw 4 is allowed only if the hand has no card of the current color. */
    @Test
    void wildDrawFourRule() {
        Player player = new Player("p1", "Player");
        player.addCard(new Card(Card.Color.BLUE, Card.Type.THREE));

        assertTrue(rules.canPlayWildDrawFour(player, Card.Color.RED));

        player.addCard(new Card(Card.Color.RED, Card.Type.ONE));

        assertFalse(rules.canPlayWildDrawFour(player, Card.Color.RED));
    }
}
