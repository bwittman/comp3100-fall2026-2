package uno.model;

public class GameEngineTest {

    public static void main(String[] args) {
        GameEngine game = new GameEngine();

        Player player = new Player("1", "Player");
        Player ai = new Player("2", "AI");

        game.addPlayer(player);
        game.addPlayer(ai);
        game.startGame();

        Card cardToPlay = null;

        for (Card card : player.getHand()) {
            if (game.getTopDiscardCard() != null
                    && (card.getColor() == game.getCurrentColor()
                    || card.getType() == game.getTopDiscardCard().getType()
                    || card.getColor() == Card.Color.WILD)) {
                cardToPlay = card;
                break;
            }
        }

        if (cardToPlay != null) {
            boolean played = game.playCard(cardToPlay);

            System.out.println("Card played: " + played);
            System.out.println("Player cards: " + player.getHandSize());
            System.out.println("Discard pile: " + game.getDiscardPileSize());

            game.completeTurn(cardToPlay);

            System.out.println("Current player: " + game.getCurrentPlayer().getName());

            Card aiDrawnCard = game.drawCard();

            System.out.println("AI drew a card: " + (aiDrawnCard != null));
            System.out.println("AI cards: " + ai.getHandSize());
        } else {
            System.out.println("No legal card found.");
        }
    }
}