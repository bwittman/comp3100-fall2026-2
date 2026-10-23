
package uno.controller;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class NetworkMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Type {
        // Lobby messages
        JOIN_REQUEST,
        JOIN_ACCEPTED,
        JOIN_REJECTED,
        LOBBY_UPDATE,
        ADD_AI,
        REMOVE_AI,
        START_GAME,
        ERROR,

        // Gameplay messages
        PLAY_CARD,
        DRAW_CARD,
        END_TURN,
        CHOOSE_COLOR,
        GAME_STATE_UPDATE,
        GAME_OVER
    }

    private final Type type;
    private final String playerName;
    private final String details;
    private final List<String> playerNames;

    // Gameplay request data
    private final String playerId;
    private final String cardId;
    private final String chosenColor;

    // Private hand data
    private final List<String> handCardIds;
    private final List<String> handCardColors;
    private final List<String> handCardTypes;

    // Shared game state
    private final String topCardId;
    private final String topCardColor;
    private final String topCardType;
    private final String currentColor;
    private final int currentPlayerIndex;
    private final List<String> playerIds;
    private final List<String> playerHandSizes;
    private final boolean gameFinished;
    private final String winnerId;

    public NetworkMessage(
            Type type,
            String playerName,
            String details) {
        this(type, playerName, details, new ArrayList<>());
    }

    public NetworkMessage(
            Type type,
            String playerName,
            String details,
            List<String> playerNames) {

        this(
                type,
                playerName,
                details,
                playerNames,
                null,
                null,
                null,
                new ArrayList<>(),
                new ArrayList<>(),
                new ArrayList<>(),
                null,
                null,
                null,
                null,
                -1,
                new ArrayList<>(),
                new ArrayList<>(),
                false,
                null
        );
    }

    // Preserves the original full constructor.
    public NetworkMessage(
            Type type,
            String playerName,
            String details,
            List<String> playerNames,
            String playerId,
            String cardId,
            String chosenColor,
            List<String> handCardIds,
            String topCardId,
            String topCardColor,
            String topCardType,
            String currentColor,
            int currentPlayerIndex,
            List<String> playerIds,
            List<String> playerHandSizes,
            boolean gameFinished,
            String winnerId) {

        this(
                type,
                playerName,
                details,
                playerNames,
                playerId,
                cardId,
                chosenColor,
                handCardIds,
                new ArrayList<>(),
                new ArrayList<>(),
                topCardId,
                topCardColor,
                topCardType,
                currentColor,
                currentPlayerIndex,
                playerIds,
                playerHandSizes,
                gameFinished,
                winnerId
        );
    }

    // Full constructor including hand card colors and types.
    public NetworkMessage(
            Type type,
            String playerName,
            String details,
            List<String> playerNames,
            String playerId,
            String cardId,
            String chosenColor,
            List<String> handCardIds,
            List<String> handCardColors,
            List<String> handCardTypes,
            String topCardId,
            String topCardColor,
            String topCardType,
            String currentColor,
            int currentPlayerIndex,
            List<String> playerIds,
            List<String> playerHandSizes,
            boolean gameFinished,
            String winnerId) {

        this.type = type;
        this.playerName = playerName;
        this.details = details;

        this.playerNames = copy(playerNames);
        this.playerId = playerId;
        this.cardId = cardId;
        this.chosenColor = chosenColor;

        this.handCardIds = copy(handCardIds);
        this.handCardColors = copy(handCardColors);
        this.handCardTypes = copy(handCardTypes);

        this.topCardId = topCardId;
        this.topCardColor = topCardColor;
        this.topCardType = topCardType;
        this.currentColor = currentColor;
        this.currentPlayerIndex = currentPlayerIndex;

        this.playerIds = copy(playerIds);
        this.playerHandSizes = copy(playerHandSizes);

        this.gameFinished = gameFinished;
        this.winnerId = winnerId;
    }

    private static List<String> copy(List<String> source) {
        return source == null
                ? new ArrayList<>()
                : new ArrayList<>(source);
    }

    public Type getType() {
        return type;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getDetails() {
        return details;
    }

    public List<String> getPlayerNames() {
        return copy(playerNames);
    }

    public String getPlayerId() {
        return playerId;
    }

    public String getCardId() {
        return cardId;
    }

    public String getChosenColor() {
        return chosenColor;
    }

    public List<String> getHandCardIds() {
        return copy(handCardIds);
    }

    public List<String> getHandCardColors() {
        return copy(handCardColors);
    }

    public List<String> getHandCardTypes() {
        return copy(handCardTypes);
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
        return copy(playerIds);
    }

    public List<String> getPlayerHandSizes() {
        return copy(playerHandSizes);
    }

    public boolean isGameFinished() {
        return gameFinished;
    }

    public String getWinnerId() {
        return winnerId;
    }
}
