package uno.controller;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class NetworkResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum ResponseType {
        JOIN_ACCEPTED,
        JOIN_REJECTED,
        LOBBY_UPDATE,
        ERROR,
        GAME_OVER,
        START_GAME,
        RETURN_TO_LOBBY,

        // The host closed the game on purpose.
        GAME_ENDED
    }

    private final ResponseType type;
    private final String message;
    private final String assignedPlayerID;
    private final List<String> lobbyPlayers;
    private final List<String> lobbyPlayerTypes;

    /**
     * Keeps existing calls working when player types are not needed.
     */
    public NetworkResponse(
            ResponseType type,
            String message,
            String assignedPlayerID,
            List<String> lobbyPlayers) {

        this(type, message, assignedPlayerID, lobbyPlayers, null);
    }

    /**
     * Includes player types in the same order as the player names.
     */
    public NetworkResponse(
            ResponseType type,
            String message,
            String assignedPlayerID,
            List<String> lobbyPlayers,
            List<String> lobbyPlayerTypes) {

        this.type = type;
        this.message = message;
        this.assignedPlayerID = assignedPlayerID;

        this.lobbyPlayers = lobbyPlayers == null
                ? new ArrayList<>()
                : new ArrayList<>(lobbyPlayers);

        this.lobbyPlayerTypes = lobbyPlayerTypes == null
                ? new ArrayList<>()
                : new ArrayList<>(lobbyPlayerTypes);
    }

    public ResponseType getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }

    public String getAssignedPlayerID() {
        return assignedPlayerID;
    }

    public List<String> getLobbyPlayers() {
        return lobbyPlayers;
    }

    public List<String> getLobbyPlayerTypes() {
        // Older serialized messages may not contain this field.
        return lobbyPlayerTypes == null
                ? new ArrayList<>()
                : lobbyPlayerTypes;
    }
}