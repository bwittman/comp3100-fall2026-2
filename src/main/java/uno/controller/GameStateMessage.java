package uno.controller;

import java.io.Serializable;
import java.util.List;

public class GameStateMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String topCardId;
    private final String topCardColor;
    private final String topCardType;
    private final String currentColor;
    private final int currentPlayerIndex;
    private final int turnDirection;

    private final List<String> playerIds;
    private final List<String> playerHandSizes;

    private final boolean gameFinished;
    private final String winnerId;
    private final String targetPlayerId;
    private final String targetPlayerName;

    // Client-specific private hand data.
    private final List<String> handCardIds;
    private final List<String> handCardColors;
    private final List<String> handCardTypes;

    // Public information shown on every screen.
    private final List<String> playerNames;
    private final String lastAction;
    private final int drawPileSize;

    /**
     * Keeps existing constructor calls working.
     * Defaults to forward turn order.
     */
    public GameStateMessage(
            String targetPlayerId,
            String targetPlayerName,
            String topCardId,
            String topCardColor,
            String topCardType,
            String currentColor,
            int currentPlayerIndex,
            List<String> playerIds,
            List<String> playerHandSizes,
            boolean gameFinished,
            String winnerId,
            List<String> handCardIds,
            List<String> handCardColors,
            List<String> handCardTypes,
            List<String> playerNames,
            String lastAction,
            int drawPileSize) {

        this(
                targetPlayerId,
                targetPlayerName,
                topCardId,
                topCardColor,
                topCardType,
                currentColor,
                currentPlayerIndex,
                playerIds,
                playerHandSizes,
                gameFinished,
                winnerId,
                handCardIds,
                handCardColors,
                handCardTypes,
                playerNames,
                lastAction,
                drawPileSize,
                1
        );
    }

    /**
     * Includes the authoritative turn direction from the host.
     */
    public GameStateMessage(
            String targetPlayerId,
            String targetPlayerName,
            String topCardId,
            String topCardColor,
            String topCardType,
            String currentColor,
            int currentPlayerIndex,
            List<String> playerIds,
            List<String> playerHandSizes,
            boolean gameFinished,
            String winnerId,
            List<String> handCardIds,
            List<String> handCardColors,
            List<String> handCardTypes,
            List<String> playerNames,
            String lastAction,
            int drawPileSize,
            int turnDirection) {

        this.topCardId = topCardId;
        this.topCardColor = topCardColor;
        this.topCardType = topCardType;
        this.currentColor = currentColor;
        this.currentPlayerIndex = currentPlayerIndex;
        this.turnDirection = turnDirection < 0 ? -1 : 1;

        this.targetPlayerId = targetPlayerId;
        this.targetPlayerName = targetPlayerName;

        this.playerIds = playerIds == null
                ? List.of()
                : List.copyOf(playerIds);

        this.playerHandSizes = playerHandSizes == null
                ? List.of()
                : List.copyOf(playerHandSizes);

        this.gameFinished = gameFinished;
        this.winnerId = winnerId;

        this.handCardIds = handCardIds == null
                ? List.of()
                : List.copyOf(handCardIds);

        this.handCardColors = handCardColors == null
                ? List.of()
                : List.copyOf(handCardColors);

        this.handCardTypes = handCardTypes == null
                ? List.of()
                : List.copyOf(handCardTypes);

        this.playerNames = playerNames == null
                ? List.of()
                : List.copyOf(playerNames);

        this.lastAction = lastAction;
        this.drawPileSize = drawPileSize;
    }

    public List<String> getHandCardIds() {
        return handCardIds;
    }

    public List<String> getHandCardColors() {
        return handCardColors;
    }

    public List<String> getHandCardTypes() {
        return handCardTypes;
    }

    public String getTopCardId() {
        return topCardId;
    }

    public String getTopCardColor() {
        return topCardColor;
    }

    public String getTopCardType() {
        return topCardType;
    }

    public String getCurrentColor() {
        return currentColor;
    }

    public int getCurrentPlayerIndex() {
        return currentPlayerIndex;
    }

    public int getTurnDirection() {
        // Older serialized messages may have a default value of zero.
        return turnDirection < 0 ? -1 : 1;
    }

    public List<String> getPlayerIds() {
        return playerIds;
    }

    public List<String> getPlayerHandSizes() {
        return playerHandSizes;
    }

    public boolean isGameFinished() {
        return gameFinished;
    }

    public String getWinnerId() {
        return winnerId;
    }

    public String getTargetPlayerId() {
        return targetPlayerId;
    }

    public String getTargetPlayerName() {
        return targetPlayerName;
    }

    public List<String> getPlayerNames() {
        return playerNames;
    }

    public String getLastAction() {
        return lastAction;
    }

    public int getDrawPileSize() {
        return drawPileSize;
    }
}