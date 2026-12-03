package uno.controller;

import java.io.Serial;
import java.io.Serializable;
import uno.model.Card;

/** A request from a client to the host, built with the static factory methods. */
public class PlayerAction implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ActionType type;
    private final String playerName;
    private final String cardId;
    private final String chosenColor;

    private PlayerAction(
            ActionType type,
            String playerName,
            String cardId,
            String chosenColor) {

        this.type = type;
        this.playerName = playerName;
        this.cardId = cardId;
        this.chosenColor = chosenColor;
    }

    public static PlayerAction joinLobby(String playerName) {
        return new PlayerAction(
                ActionType.JOIN_LOBBY,
                playerName,
                null,
                null
        );
    }

    /** @param chosenColor the color for a Wild card, or null for any other card */
    public static PlayerAction playCard(
            String cardId,
            Card.Color chosenColor) {

        String colorName = null;

        if (chosenColor != null) {
            colorName = chosenColor.name();
        }

        return new PlayerAction(
                ActionType.PLAY_CARD,
                null,
                cardId,
                colorName
        );
    }

    public static PlayerAction drawCard() {
        return new PlayerAction(
                ActionType.DRAW_CARD,
                null,
                null,
                null
        );
    }

    public static PlayerAction returnToLobby() {
        return new PlayerAction(
                ActionType.RETURN_TO_LOBBY,
                null,
                null,
                null
        );
    }

    public ActionType getType() {
        return type;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getCardId() {
        return cardId;
    }

    public String getChosenColor() {
        return chosenColor;
    }
}
