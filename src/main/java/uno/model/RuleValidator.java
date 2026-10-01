package uno.model;

/**
 * Validates whether player action is legal
 * This should contain game rule checks, however it does not manage the turns of player, ui, etc
 *
 * */
public class RuleValidator {
    //can a card be played
        //card can be played if it matches the color or type or if it's wild card
    public boolean canPlay(Card card, Card topCard, Card.Color currentColor) {
        if (card.getColor() == Card.Color.WILD) {
            return true;
        }
        if (card.getColor() == currentColor) {
            return true;
        }
        return card.getType() == topCard.getType();
    }

    /**
     * Draw Wild Four
     * can be played if players doesn't have any card matching the current color
     * */
    public boolean canPlayWildDrawFour(Player player, Card.Color currentColor) {

        for (Card card : player.getHand()) {
            if (card.getColor() == currentColor) {
                return false;
            }
        }
        return true;
    }
}
