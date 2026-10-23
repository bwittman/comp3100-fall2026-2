
package uno.controller;

/**
 * Represents a participant in the UNO lobby, including their name
 * and whether they are the host, a human client, or an AI player.
 */
public class LobbyPlayer {

    public enum PlayerType {
        HOST,
        HUMAN,
        AI
    }

    private final String name;
    private final PlayerType type;
    private final int clientId;

    public LobbyPlayer(String name, PlayerType type, int clientId) {
        this.name = name;
        this.type = type;
        this.clientId = clientId;
    }

    public String getName() {
        return name;
    }

    public PlayerType getType() {
        return type;
    }

    public int getClientId() {
        return clientId;
    }

    public boolean isAI() {
        return type == PlayerType.AI;
    }
}
