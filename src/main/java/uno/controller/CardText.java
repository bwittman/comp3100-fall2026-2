package uno.controller;

import uno.model.Card;

import java.util.Locale;

/**
 * Turns cards and game events into short display text.
 */
final class CardText {

    private CardText() {
    }

    /**
     * Describes a card, for example "7 - Blue" or "Wild - Green".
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

        return value + " - "
                + name.charAt(0)
                + name.substring(1).toLowerCase(Locale.ROOT);
    }

    /**
     * Formats a played-card announcement for humans and AI.
     */
    static String played(
            String playerName,
            Card card,
            Card.Color chosenColor,
            boolean drawnFirst) {

        return playerName
                + (drawnFirst ? " drew and played: " : " played: ")
                + describe(card, chosenColor);
    }

    /**
     * Shows only the last action.
     * The highlighted player box indicates whose turn it is.
     */
    static String actionBanner(String action) {
        if (action == null || action.isBlank()) {
            return "Game started";
        }

        return action;
    }

    /**
     * Keeps existing controller calls working while using
     * the new action-only banner.
     */
    static String withLastAction(String action, String turnText) {
        return actionBanner(action);
    }

    /**
     * Reads the color a player chose for a Wild card.
     */
    static Card.Color parseWildColor(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Choose a color for your wild card.");
        }

        Card.Color color;

        try {
            color = Card.Color.valueOf(
                    name.trim().toUpperCase(Locale.ROOT)
            );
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