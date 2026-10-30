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

        // The host closed the game on purpose (not a lost connection).
        GAME_ENDED
    }

    private final ResponseType type;
    private final String message;
    private final String assignedPlayerID;
    private final List<String> lobbyPlayers;

    public NetworkResponse(ResponseType type, String message, String assignedPlayerID, List<String> lobbyPlayers) {
        this.type = type;
        this.message = message;
        this.assignedPlayerID = assignedPlayerID;

        if (lobbyPlayers == null) {
            this.lobbyPlayers = new ArrayList<>();
        } else {
            this.lobbyPlayers = new ArrayList<>(lobbyPlayers);
        }
    }

    public ResponseType getType() { return type; }
    public String getMessage() { return message; }
    public String getAssignedPlayerID() { return assignedPlayerID; }
    public List<String> getLobbyPlayers() { return lobbyPlayers; }
}