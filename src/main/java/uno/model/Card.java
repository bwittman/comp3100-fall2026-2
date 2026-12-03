
package uno.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

/**
 * Represents a single UNO card.
 * Each card has a unique ID, color, and type.
 */
public class Card implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public enum Color {
        RED, YELLOW, GREEN, BLUE, WILD
    }

    public enum Type {
        ZERO, ONE, TWO, THREE, FOUR, FIVE,
        SIX, SEVEN, EIGHT, NINE,
        SKIP, REVERSE, DRAW_TWO, WILD, WILD_DRAW_FOUR
    }

    private final String id;
    private final Color color;
    private final Type type;

    // Each card gets a random ID so the host and clients can refer to it.
    public Card(Color color, Type type) {
        this.id = UUID.randomUUID().toString();
        this.color = color;
        this.type = type;
    }

    // Returns this card's unique identifier.
    public String getId() {
        return id;
    }

    public Color getColor() {
        return color;
    }

    public Type getType() {
        return type;
    }
}
