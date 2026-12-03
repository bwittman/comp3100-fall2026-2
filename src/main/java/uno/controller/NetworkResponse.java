package uno.controller;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * A message from the host about the lobby or session: join answers,
 * lobby updates, start, return to lobby, errors and shutdown.
 */
public class NetworkResponse implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public enum ResponseType {
        JOIN_ACCEPTED,
        JOIN_REJECTED,
        LOBBY_UPDATE,
        ERROR,
        START_GAME,
        RETURN_TO_LOBBY,

        // The host closed the game on purpose.
        GAME_ENDED
    }

    private final ResponseType type;
    private final String message;
    private final List<String> lobbyPlayers;
    private final List<String> lobbyPlayerTypes;

    /**
     * Creates a response that carries only a type and a message.
     */
    public NetworkResponse(ResponseType type, String message) {
        this(type, message, null, null);
    }

    /**
     * Includes player types in the same order as the player names.
     */
    public NetworkResponse(
            ResponseType type,
            String message,
            List<String> lobbyPlayers,
            List<String> lobbyPlayerTypes) {

        this.type = type;
        this.message = message;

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

    public List<String> getLobbyPlayers() {
        return lobbyPlayers;
    }

    public List<String> getLobbyPlayerTypes() {
        return lobbyPlayerTypes;
    }
}
