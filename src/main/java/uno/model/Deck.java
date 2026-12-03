package uno.model;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Deck: represent deck of Uno Cards
 * create the deck, store the deck, shuffle, draw
 * this doesn't decide if card is legal, game engine does that
 * */

public class Deck {
    private final List<Card> cards;

    //build a full 108 card deck and shuffle it
    public Deck() {
        cards = new ArrayList<>();
        createDeck();
        shuffle();
    }

    //create the standard uno deck
    private void createDeck() {
        Card.Color[] colors = {
                Card.Color.RED,
                Card.Color.YELLOW,
                Card.Color.GREEN,
                Card.Color.BLUE
        };
        //one zero for each color
        for (Card.Color color : colors) {
            cards.add(new Card(color, Card.Type.ZERO));
        }

        //two of each num 1-9 plus action card
        for (Card.Color color : colors) {

            for (int i = 0; i < 2; i++) {
                cards.add(new Card(color, Card.Type.ONE));
                cards.add(new Card(color, Card.Type.TWO));
                cards.add(new Card(color, Card.Type.THREE));
                cards.add(new Card(color, Card.Type.FOUR));
                cards.add(new Card(color, Card.Type.FIVE));
                cards.add(new Card(color, Card.Type.SIX));
                cards.add(new Card(color, Card.Type.SEVEN));
                cards.add(new Card(color, Card.Type.EIGHT));
                cards.add(new Card(color, Card.Type.NINE));
                cards.add(new Card(color, Card.Type.SKIP));
                cards.add(new Card(color, Card.Type.REVERSE));
                cards.add(new Card(color, Card.Type.DRAW_TWO));
            }
        }

        //four wild cards
        for (int i = 0; i < 4; i++) {
            cards.add(new Card(Card.Color.WILD, Card.Type.WILD));
        }
        //four wild draw four cards
        for (int i = 0; i < 4; i++) {
            cards.add(new Card(Card.Color.WILD, Card.Type.WILD_DRAW_FOUR));
        }
    }

    //randomize the order of cards
    public void shuffle(){
        Collections.shuffle(cards);
    }

    //remove and return top card from deck else null
    public Card draw() {

        if (cards.isEmpty()) {
            return null;
        }

        return cards.remove(cards.size() - 1);
    }
    /**
     * Adds a collection of cards back into the deck.
     *
     * <p>Used when the discard pile is recycled into
     * the draw pile.
     *
     * @param newCards the cards being returned to the deck
     */
    public void addCards(List<Card> newCards) {
        cards.addAll(newCards);
        shuffle();
    }
    //return total number of cards in deck
    public int size() {
        return cards.size();
    }


}
