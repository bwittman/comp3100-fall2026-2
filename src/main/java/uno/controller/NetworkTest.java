package uno.controller;

import org.junit.jupiter.api.Test;
import uno.model.Card;
import java.io.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the serialization and data integrity of network messages.
 */
class NetworkTest {

    @Test
    void testPlayerActionSerialization() throws IOException, ClassNotFoundException {
        // 1. Create a sample action (e.g., playing a Wild card and choosing BLUE)
        PlayerAction originalAction = PlayerAction.playWildCard(3, Card.Color.BLUE);

        // 2. Serialize to a byte array
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(originalAction);
        oos.flush();
        byte[] serializedData = baos.toByteArray();

        // 3. Deserialize from the byte array
        ByteArrayInputStream bais = new ByteArrayInputStream(serializedData);
        ObjectInputStream ois = new ObjectInputStream(bais);
        PlayerAction deserializedAction = (PlayerAction) ois.readObject();

        // 4. Verify data integrity
        assertNotNull(deserializedAction, "Deserialized action should not be null.");
        assertEquals(ActionType.PLAY_CARD, deserializedAction.getType(), "Action type should match.");
        assertNull(deserializedAction.getPlayerName(), "Player name should be null for play actions.");
        assertEquals(3, deserializedAction.getCardIndex(), "Card index should match.");
        assertEquals(Card.Color.BLUE, deserializedAction.getChosenColor(), "Chosen color should match.");
    }

    @Test
    void testNetworkResponseSerialization() throws IOException, ClassNotFoundException {
        // 1. Create a sample response (e.g., host accepting a join request)
        List<String> lobby = List.of("Hassan", "Ahmed");
        NetworkResponse originalResponse = new NetworkResponse(
                NetworkResponse.ResponseType.JOIN_ACCEPTED,
                "Welcome to the lobby",
                "1",
                lobby
        );

        // 2. Serialize to a byte array
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(originalResponse);
        oos.flush();
        byte[] serializedData = baos.toByteArray();

        // 3. Deserialize from the byte array
        ByteArrayInputStream bais = new ByteArrayInputStream(serializedData);
        ObjectInputStream ois = new ObjectInputStream(bais);
        NetworkResponse deserializedResponse = (NetworkResponse) ois.readObject();

        // 4. Verify data integrity
        assertNotNull(deserializedResponse, "Deserialized response should not be null.");
        assertEquals(NetworkResponse.ResponseType.JOIN_ACCEPTED, deserializedResponse.getType(), "Response type should match.");
        assertEquals("Welcome to the lobby", deserializedResponse.getMessage(), "Message should match.");
        assertEquals("1", deserializedResponse.getAssignedPlayerID(), "Assigned Player ID should match.");
        assertEquals(2, deserializedResponse.getLobbyPlayers().size(), "Lobby list size should match.");
        assertTrue(deserializedResponse.getLobbyPlayers().contains("Hassan"), "Lobby list should contain Hassan.");
    }

    @Test
    void testPlayerActionJoinFactory() {
        // Tests the factory method without serialization overhead
        PlayerAction joinAction = PlayerAction.joinLobby("Hassan");

        assertEquals(ActionType.JOIN_LOBBY, joinAction.getType());
        assertEquals("Hassan", joinAction.getPlayerName());
        assertEquals(-1, joinAction.getCardIndex());
        assertNull(joinAction.getChosenColor());
    }
}