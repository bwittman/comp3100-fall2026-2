package uno.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents Player
 *
 * Player has a unique ID, a display name, and a hand of cards.
 * Rules and turns are managed my game engine.
 */
public class Player {

    private final String id;
    private String name;
    private final List<Card> hand;

    public Player(String id, String name) {
        this.id = id;
        this.name = name;
        this.hand = new ArrayList<>();
    }

    //returns the player id.
    public String getId() {
        return id;
    }

    //returns player name
    public String getName() {
        return name;
    }

    //sets player name
    public void setName(String name) {
        this.name = name;
    }

   //cards currently in player hand
    public List<Card> getHand() {
        return hand;
    }

    //add card to player hand
    public void addCard(Card card) {
        hand.add(card);
    }

    /**
     * removes a card from the player hand.
     *
     * @param card : the card to remove
     * @return true if the card was removed
     */
    public boolean removeCard(Card card) {
        return hand.remove(card);
    }

    //returns number of card in player hand
    public int getHandSize() {
        return hand.size();
    }
}