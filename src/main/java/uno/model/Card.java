package uno.model;

/**
 * This represents a Card.
 * Card will have color and type. Also game rules and player action will be handled by game engine.
 * */
public class Card {
    public enum Color{
        RED,
        YELLOW,
        GREEN,
        BLUE,
        WILD
    }
    public enum Type {
        ZERO,
        ONE,
        TWO,
        THREE,
        FOUR,
        FIVE,
        SIX,
        SEVEN,
        EIGHT,
        NINE,
        SKIP,
        REVERSE,
        DRAW_TWO,
        WILD,
        WILD_DRAW_FOUR
    }
    private final Color color;
    private final Type type;

    public Card(Color color, Type type) {
        this.color = color;
        this.type = type;
    }
    public Color getColor() {
        return color;
    }
    public Type getType() {
        return type;
    }
}
