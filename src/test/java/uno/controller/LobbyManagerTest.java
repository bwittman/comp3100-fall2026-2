package uno.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests who can be in the lobby: the host, humans, and AI players.
 */
class LobbyManagerTest {

    private LobbyManager lobby;

    @BeforeEach
    void createLobby() {
        lobby = new LobbyManager(4, "Abiral");
    }

    /** The names in the lobby, in order, e.g. [Abiral, AI 1]. */
    private List<String> names() {
        return lobby.getPlayers().stream().map(LobbyPlayer::getName).toList();
    }

    /** The host is the first player in a new lobby. */
    @Test
    void hostIsFirst() {
        assertEquals(1, lobby.getPlayers().size());
        assertEquals("Abiral", lobby.getPlayers().get(0).getName());
        assertEquals(LobbyPlayer.PlayerType.HOST,
                lobby.getPlayers().get(0).getType());
    }

    /** A lobby size outside 2-6 or an empty host name is rejected. */
    @Test
    void badSetupRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LobbyManager(1, "A"));
        assertThrows(IllegalArgumentException.class, () -> new LobbyManager(7, "A"));
        assertThrows(IllegalArgumentException.class, () -> new LobbyManager(4, "  "));
    }

    /** A human can join with an unused name. */
    @Test
    void humanJoins() {
        assertTrue(lobby.addHuman("Hussein", 1));
        assertEquals(List.of("Abiral", "Hussein"), names());
    }

    /** A name already in use is rejected, ignoring case and spaces. */
    @Test
    void duplicateName() {
        lobby.addHuman("Hussein", 1);

        assertFalse(lobby.addHuman(" hussein ", 2));
        assertFalse(lobby.addHuman("ABIRAL", 3));
        assertEquals(2, lobby.getPlayers().size());
    }

    /** Names of humans, the host and AI players all count as taken. */
    @Test
    void nameTaken() {
        lobby.addAI("AI 1");

        assertTrue(lobby.isNameTaken("ai 1"));
        assertTrue(lobby.isNameTaken(" Abiral "));
        assertFalse(lobby.isNameTaken("Someone"));
    }

    /** Nobody can join once the lobby is full. */
    @Test
    void lobbyFull() {
        lobby.addHuman("A", 1);
        lobby.addHuman("B", 2);
        lobby.addAI("AI 1");

        assertTrue(lobby.isFull());
        assertFalse(lobby.addHuman("C", 3));
        assertFalse(lobby.addAI("AI 2"));
    }

    /** A game can only start with at least two players. */
    @Test
    void needsTwoPlayers() {
        assertFalse(lobby.canStart());

        lobby.addAI("AI 1");

        assertTrue(lobby.canStart());
    }

    /** A human is removed using their connection (client) id. */
    @Test
    void removeHuman() {
        lobby.addHuman("Hussein", 7);
        lobby.addHuman("Hassan", 8);

        assertTrue(lobby.removeHuman(7));
        assertFalse(lobby.removeHuman(7));
        assertEquals(List.of("Abiral", "Hassan"), names());
    }

    /** Removing an AI renumbers the remaining AIs in order. */
    @Test
    void aiRenumbered() {
        lobby.addAI("AI 1");
        lobby.addAI("AI 2");
        lobby.addAI("AI 3");

        lobby.removeAI("AI 1");

        assertEquals(List.of("Abiral", "AI 1", "AI 2"), names());
    }

    /** Adding an AI after a removal keeps the numbers in order. */
    @Test
    void aiAddedAfterRemoval() {
        lobby.addAI("AI 1");
        lobby.addAI("AI 2");
        lobby.removeAI("AI 1");
        lobby.addAI("AI 2");

        assertEquals(List.of("Abiral", "AI 1", "AI 2"), names());
    }

    /** Renumbering AIs never renames or moves human players. */
    @Test
    void humansNotRenamed() {
        lobby.addAI("AI 1");
        lobby.addHuman("Hussein", 1);
        lobby.addAI("AI 2");

        lobby.removeAI("AI 1");

        assertEquals(List.of("Abiral", "Hussein", "AI 1"), names());
        assertEquals(LobbyPlayer.PlayerType.HUMAN,
                lobby.getPlayers().get(1).getType());
    }

    /** Removing an unknown AI leaves the lobby unchanged. */
    @Test
    void removeUnknownAi() {
        lobby.addAI("AI 1");

        assertFalse(lobby.removeAI("AI 9"));
        assertEquals(2, lobby.getPlayers().size());
    }
}