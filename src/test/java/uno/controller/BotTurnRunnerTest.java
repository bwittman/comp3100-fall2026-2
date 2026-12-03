package uno.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uno.model.BotStrategy;
import uno.model.Card;
import uno.model.GameEngine;
import uno.model.Player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests the description of what an AI player did on its turn.
 * The AI's decisions are replaced by tiny fake strategies so the result
 * is the same every time.
 */
class BotTurnRunnerTest {

    private GameEngine engine;
    private Player bot;
    private Player other;

    @BeforeEach
    void startGame() {
        engine = new GameEngine();
        bot = new Player("ai-Bot", "Bot");
        other = new Player("host", "Abiral");

        engine.addPlayer(bot);   // the bot is the current player
        engine.addPlayer(other);
        engine.startGame();
    }

    /** A card in the active color, so it can always be played. */
    private Card playable() {
        return new Card(engine.getCurrentColor(), Card.Type.ZERO);
    }

    /** An AI that plays a card is reported as "played ...". */
    @Test
    void botPlays() {
        Card card = playable();
        bot.addCard(card);
        BotStrategy plays = (game, player) -> game.playCard(card);

        String text = BotTurnRunner.takeTurn(engine, plays, bot);

        assertEquals("Bot played: 0 - " + capitalized(card.getColor()), text);
    }

    /** An AI that draws and plays the card is reported as "drew and played ...". */
    @Test
    void botDrawsAndPlays() {
        Card card = playable();
        BotStrategy drawsThenPlays = (game, player) -> {
            player.addCard(card); // the drawn card
            game.playCard(card);
        };

        String text = BotTurnRunner.takeTurn(engine, drawsThenPlays, bot);

        assertEquals("Bot drew and played: 0 - " + capitalized(card.getColor()), text);
    }

    /** An AI that only draws is reported as "drew a card". */
    @Test
    void botDraws() {
        BotStrategy drawsOnly = (game, player) -> game.drawCard();

        assertEquals("Bot drew a card",
                BotTurnRunner.takeTurn(engine, drawsOnly, bot));
    }

    /** An AI that does nothing is reported as "passed". */
    @Test
    void botPasses() {
        BotStrategy doesNothing = (game, player) -> { };

        assertEquals("Bot passed",
                BotTurnRunner.takeTurn(engine, doesNothing, bot));
    }

    /** If the AI fails, the turn is passed so the game does not freeze. */
    @Test
    void botCrashes() {
        BotStrategy crashes = (game, player) -> {
            throw new IllegalStateException("No cards are available to draw.");
        };

        String text = BotTurnRunner.takeTurn(engine, crashes, bot);

        assertEquals("Bot passed", text);
        assertSame(other, engine.getCurrentPlayer());
    }

    /** RED becomes Red, as in the action messages. */
    private String capitalized(Card.Color color) {
        String name = color.name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }
}
