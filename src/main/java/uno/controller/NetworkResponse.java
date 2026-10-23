package uno.controller;

import java.io.Serializable;
import java.util.List;
import java.util.Collections;

public class NetworkResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum ResponseType{
        JOIN_ACCEPTED, JOIN_REJECTED, LOBBY_UPDATE, SESSION_ENDED, ERROR
    }


    public final ResponseType type;
    private final String message;
    private final String assignedPlayerID;
    private final List<String> lobbyPlayers;

    public NetworkResponse(ResponseType type, String message, String assignedPlayerID) {
        this(type, message, assignedPlayerID, Collections.emptyList());
    }

    public NetworkResponse(ResponseType type, String message, String assignedPlayerID, List<String> lobbyPlayers) {
        if (type == null) {
            throw new IllegalArgumentException("ResponseType cannot be null.");
        }

        this.type = type;
        this.message = message;
        this.assignedPlayerID = assignedPlayerID;
        if (lobbyPlayers == null) {
            this.lobbyPlayers = List.of();
        }
        else {
            this.lobbyPlayers = List.copyOf(lobbyPlayers);
        }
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
}

