package uno.controller;

import uno.model.Card;

/**
 * Turns cards and game events into the short texts shown on the screens.
 */
final class CardText {

    private CardText() {
    }

    /**
     * Describes a card the way the design document shows it,
     * e.g. "7 - Blue", "Skip - Red", "Wild - Green" (chosen color).
     *
     * @param chosenColor the color picked for a Wild card (may be null)
     */
    static String describe(Card card, Card.Color chosenColor) {
        String value;

        switch (card.getType()) {
            case ZERO -> value = "0";
            case ONE -> value = "1";
            case TWO -> value = "2";
            case THREE -> value = "3";
            case FOUR -> value = "4";
            case FIVE -> value = "5";
            case SIX -> value = "6";
            case SEVEN -> value = "7";
            case EIGHT -> value = "8";
            case NINE -> value = "9";
            case SKIP -> value = "Skip";
            case REVERSE -> value = "Reverse";
            case DRAW_TWO -> value = "Draw 2";
            case WILD -> value = "Wild";
            case WILD_DRAW_FOUR -> value = "Wild Draw 4";
            default -> value = card.getType().name();
        }

        Card.Color color = card.getColor();

        if (color == Card.Color.WILD && chosenColor != null) {
            color = chosenColor;
        }

        if (color == Card.Color.WILD) {
            return value;
        }

        String name = color.name();
        return value + " - " + name.charAt(0) + name.substring(1).toLowerCase();
    }

    /** Puts the last action in front of the turn text for the status line. */
    static String withLastAction(String action, String turnText) {
        if (action == null || action.isEmpty()) {
            return turnText;
        }

        return action + "  |  " + turnText;
    }

    /**
     * Reads the color a player chose for a Wild card.
     *
     * @throws IllegalArgumentException if it is missing, not a color,
     *                                  or WILD itself
     */
    static Card.Color parseWildColor(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Choose a color for your wild card.");
        }

        Card.Color color;

        try {
            color = Card.Color.valueOf(
                    name.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid color. Choose RED, BLUE, GREEN, or YELLOW.");
        }

        if (color == Card.Color.WILD) {
            throw new IllegalArgumentException(
                    "Choose RED, BLUE, GREEN, or YELLOW.");
        }

        return color;
    }
}