package uno.model;

/**
 * Checks the bot's Wild Draw Four behavior.
 *
 * Verifies the chosen color, draw penalty, and next player.
 */
public class GameEngineTest {

    public static void main(String[] args) {
        GameEngine game = new GameEngine();
        Player player = new Player("1", "Player");
        Player ai = new Player("2", "AI");
        game.addPlayer(player);
        game.addPlayer(ai);
        game.startGame();

        // Give the bot a known hand so the result is predictable.
        ai.getHand().clear();
        ai.addCard(new Card(Card.Color.WILD, Card.Type.WILD_DRAW_FOUR));
        ai.addCard(new Card(Card.Color.BLUE, Card.Type.THREE));
        ai.addCard(new Card(Card.Color.BLUE, Card.Type.FIVE));
        ai.addCard(new Card(Card.Color.GREEN, Card.Type.TWO));

        // Set red as the active color and move to the bot's turn.
        game.chooseColor(Card.Color.RED);
        game.nextTurn();

        BotStrategy strategy = new SimpleBotStrategy();
        strategy.takeTurn(game, ai);

        // Check that the bot played +4, chose blue, and skipped the player.
        if (game.getTopDiscardCard().getType() != Card.Type.WILD_DRAW_FOUR
                || game.getCurrentColor() != Card.Color.BLUE
                || player.getHandSize() != 11
                || ai.getHandSize() != 3
                || game.getCurrentPlayer() != ai) {
            throw new IllegalStateException("Bot Wild Draw Four test failed.");
        }

        System.out.println("Bot Wild Draw Four test passed.");
        System.out.println("Active color: " + game.getCurrentColor());
        System.out.println("Player cards: " + player.getHandSize());
        System.out.println("AI cards: " + ai.getHandSize());
        System.out.println("Current player: " + game.getCurrentPlayer().getName());
    }
}