package uno.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uno.model.Card;
import uno.model.GameEngine;
import uno.model.Player;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the game state that the host sends to each connected player.
 */
class GameStateBuilderTest {

    private GameEngine engine;
    private Player host;
    private Player clientOne;
    private Player clientTwo;
    private Player ai;

    @BeforeEach
    void startGame() {
        engine = new GameEngine();
        host = new Player("host", "Abiral");
        clientOne = new Player("client-1", "Hussein");
        clientTwo = new Player("client-2", "Hassan");
        ai = new Player("ai-AI 1", "AI 1");

        engine.addPlayer(host);
        engine.addPlayer(clientOne);
        engine.addPlayer(clientTwo);
        engine.addPlayer(ai);
        engine.startGame();
    }

    private Map<Integer, GameStateMessage> build(Set<String> botIds) {
        return GameStateBuilder.buildForClients(
                engine, botIds, false, "Abiral played 7 - Blue");
    }

    /** Only connected human clients get a state message (not host or AI). */
    @Test
    void onlyClientsGetState() {
        Map<Integer, GameStateMessage> states = build(Set.of());

        assertEquals(Set.of(1, 2), states.keySet());
    }

    /** A client that was replaced by an AI no longer gets messages. */
    @Test
    void botClientGetsNothing() {
        Map<Integer, GameStateMessage> states = build(Set.of("client-2"));

        assertEquals(Set.of(1), states.keySet());
    }

    /** Each client receives only its own hand. */
    @Test
    void ownHandOnly() {
        Map<Integer, GameStateMessage> states = build(Set.of());

        List<String> expected = clientOne.getHand().stream().map(Card::getId).toList();
        GameStateMessage message = states.get(1);

        assertEquals(expected, message.getHandCardIds());
        assertEquals("client-1", message.getTargetPlayerId());
        assertEquals("Hussein", message.getTargetPlayerName());
    }

    /** Everyone sees all player names and how many cards each has. */
    @Test
    void namesAndSizes() {
        GameStateMessage message = build(Set.of()).get(2);

        assertEquals(List.of("Abiral", "Hussein", "Hassan", "AI 1"),
                message.getPlayerNames());
        assertEquals(List.of("7", "7", "7", "7"), message.getPlayerHandSizes());
    }

    /** The message carries the top card, current color, turn and draw pile size. */
    @Test
    void publicInfo() {
        GameStateMessage message = build(Set.of()).get(1);
        Card top = engine.getTopDiscardCard();

        assertEquals(top.getType().name(), message.getTopCardType());
        assertEquals(engine.getCurrentColor().name(), message.getCurrentColor());
        assertEquals(0, message.getCurrentPlayerIndex());
        assertEquals(engine.getDeckSize(), message.getDrawPileSize());
    }

    /** The message carries the last action text. */
    @Test
    void lastAction() {
        GameStateMessage message = build(Set.of()).get(1);

        assertEquals("Abiral played 7 - Blue", message.getLastAction());
    }

    /** The "game finished" flag is passed on. */
    @Test
    void finishedFlag() {
        GameStateMessage message = GameStateBuilder
                .buildForClients(engine, Set.of(), true, null)
                .get(1);

        assertTrue(message.isGameFinished());
        assertFalse(build(Set.of()).get(1).isGameFinished());
    }

    /** Nothing is built before the game has a top card. */
    @Test
    void notStartedYet() {
        GameEngine notStarted = new GameEngine();
        notStarted.addPlayer(new Player("client-1", "Early"));

        assertTrue(GameStateBuilder
                .buildForClients(notStarted, Set.of(), false, null)
                .isEmpty());
    }
}