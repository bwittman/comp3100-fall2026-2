package uno.controller;

import java.io.Serializable;
import uno.model.Card;

/**
 * Represents a serializable action message sent from client to host server
 */
public class PlayerAction implements Serializable {

    private static final long serialVersionUID = 1L;
    private final ActionType type;
    private final String playerName;
    private final int cardIndex;
    private final Card.Color chosenColor;

    /**
     * Constructs a new PlayerAction with the fields below.
     * @param type              type of action being requested
     * @param playerName        player's display name
     * @param cardIndex         0-based hand index of the card being played. -1 if not applicable.
     * @param chosenColor       the chosen active color for a wild card. Null if not applicable.
     */
    public PlayerAction(ActionType type, String playerName, int cardIndex, Card.Color chosenColor) {
        if (type == null){
            throw new IllegalArgumentException("ActionType cannot be null");
        }
        this.type = type;
        this.playerName = playerName;
        this.cardIndex = cardIndex;
        this.chosenColor = chosenColor;
    }

    //Factory methods
    public static PlayerAction joinLobby(String playerName) {
        return new PlayerAction(ActionType.JOIN_LOBBY, playerName, -1, null);
    }

    public static PlayerAction leaveLobby() {
        return new PlayerAction(ActionType.LEAVE_LOBBY, null, -1, null);
    }

    public static PlayerAction playCard(int cardIndex) {
        return new PlayerAction(ActionType.PLAY_CARD, null, cardIndex, null);
    }

    public static PlayerAction playWildCard(int cardIndex, Card.Color chosenColor) {
        return new PlayerAction(ActionType.PLAY_CARD, null, cardIndex, chosenColor);
    }

    public static PlayerAction drawCard() {
        return new PlayerAction(ActionType.DRAW_CARD, null, -1, null);
    }

    public static PlayerAction chooseColor(Card.Color chosenColor) {
        return new PlayerAction(ActionType.CHOOSE_COLOR, null, -1, chosenColor);
    }

    public static PlayerAction exitGame() {
        return new PlayerAction(ActionType.EXIT_GAME, null, -1, null);
    }

    public ActionType getType() {
        return type;
    }

    public String getPlayerName() {
        return playerName;
    }

    public int getCardIndex() {
        return cardIndex;
    }

    public Card.Color getChosenColor() {
        return chosenColor;
    }
}
