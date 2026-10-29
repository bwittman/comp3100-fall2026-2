package uno.controller;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class GameStateMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String topCardId;
    private final String topCardColor;
    private final String topCardType;
    private final String currentColor;
    private final int currentPlayerIndex;
    private final List<String> playerIds;
    private final List<String> playerHandSizes;
    private final boolean gameFinished;
    private final String winnerId;
    private final String targetPlayerId;
    private final String targetPlayerName;

    // Client-specific private hand data
    private final List<String> handCardIds;
    private final List<String> handCardColors;
    private final List<String> handCardTypes;

    // Shown on every screen: real names, what just happened, draw pile size
    private final List<String> playerNames;
    private final String lastAction;
    private final int drawPileSize;

    public GameStateMessage(
            String targetPlayerId, String targetPlayerName,
            String topCardId, String topCardColor, String topCardType, String currentColor,
            int currentPlayerIndex, List<String> playerIds, List<String> playerHandSizes,
            boolean gameFinished, String winnerId,
            List<String> handCardIds, List<String> handCardColors, List<String> handCardTypes,
            List<String> playerNames, String lastAction, int drawPileSize) {

        this.topCardId = topCardId;
        this.topCardColor = topCardColor;
        this.topCardType = topCardType;
        this.currentColor = currentColor;
        this.currentPlayerIndex = currentPlayerIndex;
        this.targetPlayerId = targetPlayerId;
        this.targetPlayerName = targetPlayerName;

        if (playerIds == null) {
            this.playerIds = List.copyOf(new ArrayList<>());
        } else {
            this.playerIds = List.copyOf(playerIds);
        }

        if (playerHandSizes == null) {
            this.playerHandSizes = List.copyOf(new ArrayList<>());
        } else {
            this.playerHandSizes = List.copyOf(playerHandSizes);
        }

        this.gameFinished = gameFinished;
        this.winnerId = winnerId;

        if (handCardIds == null) {
            this.handCardIds = List.copyOf(new ArrayList<>());
        } else {
            this.handCardIds = List.copyOf(handCardIds);
        }

        if (handCardColors == null) {
            this.handCardColors = List.copyOf(new ArrayList<>());
        } else {
            this.handCardColors = List.copyOf(handCardColors);
        }

        if (handCardTypes == null) {
            this.handCardTypes = List.copyOf(new ArrayList<>());
        } else {
            this.handCardTypes = List.copyOf(handCardTypes);
        }

        if (playerNames == null) {
            this.playerNames = List.copyOf(new ArrayList<>());
        } else {
            this.playerNames = List.copyOf(playerNames);
        }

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