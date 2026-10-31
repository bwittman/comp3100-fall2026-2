package uno.controller;

import org.junit.jupiter.api.Test;
import uno.model.Card;

import java.util.List;
import java.io.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the network message structures
 */
class NetworkTest {

    /** A join action stores the name and leaves card fields null. */
    @Test
    void joinLobbyAction() {
        PlayerAction action = PlayerAction.joinLobby("Hassan");

        assertEquals(ActionType.JOIN_LOBBY, action.getType());
        assertEquals("Hassan", action.getPlayerName());
        assertNull(action.getCardId());
        assertNull(action.getChosenColor());
    }

    /** A play action stores the card ID and chosen color string. */
    @Test
    void playCardAction() {
        PlayerAction action = PlayerAction.playCard("card-123", Card.Color.BLUE);

        assertEquals(ActionType.PLAY_CARD, action.getType());
        assertEquals("card-123", action.getCardId());
        assertEquals("BLUE", action.getChosenColor());
        assertNull(action.getPlayerName());
    }

    /** A play action for a standard card handles a null color safely. */
    @Test
    void playCardActionNoColor() {
        PlayerAction action = PlayerAction.playCard("card-456", null);

        assertEquals(ActionType.PLAY_CARD, action.getType());
        assertEquals("card-456", action.getCardId());
        assertNull(action.getChosenColor());
    }

    /** A draw action has no name, card ID, or color. */
    @Test
    void drawCardAction() {
        PlayerAction action = PlayerAction.drawCard();

        assertEquals(ActionType.DRAW_CARD, action.getType());
        assertNull(action.getPlayerName());
        assertNull(action.getCardId());
        assertNull(action.getChosenColor());
    }

    /** NetworkResponse replaces null lists with empty lists so loops do not crash. */
    @Test
    void networkResponseNullLists() {
        NetworkResponse response = new NetworkResponse(
                NetworkResponse.ResponseType.LOBBY_UPDATE,
                "Test Message",
                "1",
                null,
                null
        );

        assertTrue(response.getLobbyPlayers().isEmpty());
        assertTrue(response.getLobbyPlayerTypes().isEmpty());
    }

    /** The older NetworkResponse constructor safely defaults the types list to empty. */
    @Test
    void networkResponseLegacyConstructor() {
        NetworkResponse response = new NetworkResponse(
                NetworkResponse.ResponseType.LOBBY_UPDATE,
                "Test Message",
                "1",
                List.of("Hassan")
        );

        assertEquals(1, response.getLobbyPlayers().size());
        assertTrue(response.getLobbyPlayerTypes().isEmpty());
    }

    /** The game state message converts any negative direction to -1 and positive to 1. */
    @Test
    void gameStateTurnDirection() {
        GameStateMessage reverse = new GameStateMessage(
                "p1", "Player", "c1", "RED", "ZERO", "RED",
                0, List.of(), List.of(), false, null,
                List.of(), List.of(), List.of(), List.of(), "", 5,
                -10, // Passing an extreme negative direction
                List.of()
        );
        assertEquals(-1, reverse.getTurnDirection());

        GameStateMessage forward = new GameStateMessage(
                "p1", "Player", "c1", "RED", "ZERO", "RED",
                0, List.of(), List.of(), false, null,
                List.of(), List.of(), List.of(), List.of(), "", 5,
                10, // Passing an extreme positive direction
                List.of()
        );
        assertEquals(1, forward.getTurnDirection());
    }

    /** GameStateMessage replaces null card lists with empty lists. */
    @Test
    void gameStateNullLists() {
        GameStateMessage state = new GameStateMessage(
                "p1", "Player", "c1", "RED", "ZERO", "RED",
                0, null, null, false, null,
                null, null, null, null, "", 5, 1, null
        );

        assertTrue(state.getPlayableCardIds().isEmpty());
        assertTrue(state.getHandCardIds().isEmpty());
        assertTrue(state.getPlayerIds().isEmpty());
    }

    /** The match results Entry stores the rank, name, type, and card count correctly. */
    @Test
    void matchResultsEntryData() {
        MatchResultsMessage.Entry entry = new MatchResultsMessage.Entry(
                1, "Hussein", "Human", 0
        );

        assertEquals(1, entry.getRank());
        assertEquals("Hussein", entry.getPlayerName());
        assertEquals("Human", entry.getType());
        assertEquals(0, entry.getCardsLeft());
    }

    /** The match results message returns an unmodifiable list of entries. */
    @Test
    void matchResultsUnmodifiableEntries() {
        MatchResultsMessage.Entry entry = new MatchResultsMessage.Entry(1, "A", "AI", 0);
        MatchResultsMessage message = new MatchResultsMessage("A", "AI", List.of(entry));

        assertThrows(UnsupportedOperationException.class, () -> {
            message.getEntries().add(new MatchResultsMessage.Entry(2, "B", "Human", 5));
        });
    }

    /** A PlayerAction retains its type, card ID, and color string after serialization. */
    @Test
    void testPlayerActionSerialization() throws Exception {
        PlayerAction original = PlayerAction.playCard("card-999", Card.Color.RED);

        PlayerAction received = (PlayerAction) simulateNetworkTransfer(original);

        assertNotNull(received);
        assertEquals(ActionType.PLAY_CARD, received.getType());
        assertEquals("card-999", received.getCardId());
        assertEquals("RED", received.getChosenColor());
        assertNull(received.getPlayerName());
    }

    /** A NetworkResponse retains its lists and string values after serialization. */
    @Test
    void testNetworkResponseSerialization() throws Exception {
        NetworkResponse original = new NetworkResponse(
                NetworkResponse.ResponseType.JOIN_ACCEPTED,
                "Welcome to the lobby",
                "1",
                List.of("Abiral", "Hassan")
        );

        NetworkResponse received = (NetworkResponse) simulateNetworkTransfer(original);

        assertNotNull(received);
        assertEquals(NetworkResponse.ResponseType.JOIN_ACCEPTED, received.getType());
        assertEquals("Welcome to the lobby", received.getMessage());
        assertEquals("1", received.getAssignedPlayerID());
        assertEquals(2, received.getLobbyPlayers().size());
        assertEquals("Hassan", received.getLobbyPlayers().get(1));
    }

    /** A MatchResultsMessage successfully serializes its nested Entry objects. */
    @Test
    void testMatchResultsSerialization() throws Exception {
        MatchResultsMessage.Entry entry = new MatchResultsMessage.Entry(1, "Hussein", "Human", 0);
        MatchResultsMessage original = new MatchResultsMessage("Hussein", "Human", List.of(entry));

        MatchResultsMessage received = (MatchResultsMessage) simulateNetworkTransfer(original);

        assertNotNull(received);
        assertEquals("Hussein", received.getWinnerName());
        assertEquals(1, received.getEntries().size());

        MatchResultsMessage.Entry receivedEntry = received.getEntries().get(0);
        assertEquals(1, receivedEntry.getRank());
        assertEquals("Hussein", receivedEntry.getPlayerName());
        assertEquals(0, receivedEntry.getCardsLeft());
    }

    /**
     * Helper method that simulates sending an object over a socket.
     * It writes the object to a byte array, then reads it back into a new object.
     */
    private Object simulateNetworkTransfer(Object original) throws Exception {
        // 1. Serialize out to bytes
        ByteArrayOutputStream byteOut = new ByteArrayOutputStream();
        ObjectOutputStream objectOut = new ObjectOutputStream(byteOut);
        objectOut.writeObject(original);
        objectOut.flush();

        // 2. Deserialize in from bytes
        ByteArrayInputStream byteIn = new ByteArrayInputStream(byteOut.toByteArray());
        ObjectInputStream objectIn = new ObjectInputStream(byteIn);
        return objectIn.readObject();
    }
}