package uno.controller;

import uno.model.Card;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * Everything one client needs to draw the game screen: the public table
 * state plus that client's own hand. The host builds one per client.
 */
public class GameStateMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 2L;

    // Who this message is for.
    private final String targetPlayerId;
    private final String targetPlayerName;

    // Public table state, the same for every client.
    private final Card topCard;
    private final String currentColor;
    private final int currentPlayerIndex;
    private final int turnDirection;
    private final int drawPileSize;
    private final String lastAction;
    private final boolean gameFinished;

    // Every player's ID, name and card count, in turn order.
    private final List<String> playerIds;
    private final List<String> playerNames;
    private final List<String> playerHandSizes;

    // Private to the receiving client.
    private final List<Card> hand;
    private final List<String> playableCardIds;
    private final boolean canKeepDrawnCard;

    /**
     * Builds the message for one client (see GameStateBuilder).
     * A negative turn direction is stored as -1, anything else as 1.
     */
    public GameStateMessage(
            String targetPlayerId,
            String targetPlayerName,
            Card topCard,
            String currentColor,
            int currentPlayerIndex,
            int turnDirection,
            int drawPileSize,
            String lastAction,
            boolean gameFinished,
            List<String> playerIds,
            List<String> playerNames,
            List<String> playerHandSizes,
            List<Card> hand,
            List<String> playableCardIds,
            boolean canKeepDrawnCard) {

        this.targetPlayerId = targetPlayerId;
        this.targetPlayerName = targetPlayerName;
        this.topCard = topCard;
        this.currentColor = currentColor;
        this.currentPlayerIndex = currentPlayerIndex;
        this.turnDirection = turnDirection < 0 ? -1 : 1;
        this.drawPileSize = drawPileSize;
        this.lastAction = lastAction;
        this.gameFinished = gameFinished;

        // Copies so the message is a snapshot of the game.
        this.playerIds = List.copyOf(playerIds);
        this.playerNames = List.copyOf(playerNames);
        this.playerHandSizes = List.copyOf(playerHandSizes);
        this.hand = List.copyOf(hand);
        this.playableCardIds = List.copyOf(playableCardIds);
        this.canKeepDrawnCard = canKeepDrawnCard;
    }

    public String getTargetPlayerId() {
        return targetPlayerId;
    }

    public String getTargetPlayerName() {
        return targetPlayerName;
    }

    public Card getTopCard() {
        return topCard;
    }

    public String getCurrentColor() {
        return currentColor;
    }

    public int getCurrentPlayerIndex() {
        return currentPlayerIndex;
    }

    public int getTurnDirection() {
        return turnDirection;
    }

    public int getDrawPileSize() {
        return drawPileSize;
    }

    public String getLastAction() {
        return lastAction;
    }

    public boolean isGameFinished() {
        return gameFinished;
    }

    public List<String> getPlayerIds() {
        return playerIds;
    }

    public List<String> getPlayerNames() {
        return playerNames;
    }

    public List<String> getPlayerHandSizes() {
        return playerHandSizes;
    }

    public List<Card> getHand() {
        return hand;
    }

    public List<String> getPlayableCardIds() {
        return playableCardIds;
    }

    public boolean canKeepDrawnCard() {
        return canKeepDrawnCard;
    }
}
