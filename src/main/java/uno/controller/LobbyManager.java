
package uno.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Manages the participants in a UNO lobby, including the host,
 * human players, and AI players. It also enforces the maximum
 * player capacity and provides information about the lobby state.
 */
public class LobbyManager {

    private final int maxPlayers;
    private final List<LobbyPlayer> players = new ArrayList<>();

    /**
     * Creates a lobby with the specified maximum capacity and adds
     * the host as the first participant.
     *
     * @param maxPlayers the maximum number of participants allowed
     * @param hostName the name of the host
     * @throws IllegalArgumentException if the capacity or host name is invalid
     */
    public LobbyManager(int maxPlayers, String hostName) {
        if (maxPlayers < 2 || maxPlayers > 6) {
            throw new IllegalArgumentException(
                    "UNO requires between 2 and 6 players.");
        }

        if (hostName == null || hostName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Host name cannot be empty.");
        }

        this.maxPlayers = maxPlayers;

        players.add(new LobbyPlayer(
                hostName.trim(),
                LobbyPlayer.PlayerType.HOST,
                -1
        ));
    }

    /**
     * Adds a human player to the lobby if the name is valid, unique,
     * and the lobby has an available slot.
     *
     * @param name the name of the human player
     * @param clientId the ID identifying the player's network connection
     * @return true if the player was added; false otherwise
     */
    public synchronized boolean addHuman(String name, int clientId) {
        if (name == null || name.trim().isEmpty()
                || isFull() || hasName(name)) {
            return false;
        }

        players.add(new LobbyPlayer(
                name.trim(),
                LobbyPlayer.PlayerType.HUMAN,
                clientId
        ));

        return true;
    }

    /**
     * Adds an AI player to the lobby if the name is valid, unique,
     * and the lobby has an available slot.
     *
     * @param name the name assigned to the AI player
     * @return true if the AI player was added; false otherwise
     */
    public synchronized boolean addAI(String name) {
        if (name == null || name.trim().isEmpty()
                || isFull() || hasName(name)) {
            return false;
        }

        players.add(new LobbyPlayer(
                name.trim(),
                LobbyPlayer.PlayerType.AI,
                -1
        ));

        return true;
    }

    /**
     * Removes an AI player from the lobby by name.
     *
     * @param name the name of the AI player to remove
     * @return true if an AI player was removed; false otherwise
     */
    public synchronized boolean removeAI(String name) {
        return players.removeIf(player ->
                player.isAI() && player.getName().equals(name));
    }

    /**
     * Removes a human player from the lobby using their network client ID.
     *
     * @param clientId the ID of the disconnected or removed client
     * @return true if a human player was removed; false otherwise
     */
    public synchronized boolean removeHuman(int clientId) {
        return players.removeIf(player ->
                player.getType() == LobbyPlayer.PlayerType.HUMAN
                        && player.getClientId() == clientId);
    }

    /**
     * Checks whether the lobby has reached its maximum player capacity.
     *
     * @return true if the lobby is full; false otherwise
     */
    public synchronized boolean isFull() {
        return players.size() >= maxPlayers;
    }

    /**
     * Checks whether the lobby has enough participants to start a game.
     *
     * @return true if at least two players are present; false otherwise
     */
    public synchronized boolean canStart() {
        return players.size() >= 2;
    }

    /**
     * Calculates how many additional participants can join the lobby.
     *
     * @return the number of available player slots
     */
    public synchronized int getAvailableSlots() {
        return maxPlayers - players.size();
    }

    /**
     * Returns the maximum number of participants allowed in the lobby.
     *
     * @return the configured maximum player count
     */
    public synchronized int getMaxPlayers() {
        return maxPlayers;
    }

    /**
     * Returns an unmodifiable snapshot of the current lobby participants.
     *
     * @return a read-only list containing the current players
     */
    public synchronized List<LobbyPlayer> getPlayers() {
        return Collections.unmodifiableList(
                new ArrayList<>(players));
    }

    /**
     * Checks whether a player with the specified name already exists,
     * ignoring leading and trailing whitespace and capitalization.
     *
     * @param name the player name to check
     * @return true if the name is already in use; false otherwise
     */
    private boolean hasName(String name) {
        String normalizedName = name.trim();

        return players.stream().anyMatch(player ->
                player.getName().equalsIgnoreCase(normalizedName));
    }
}
