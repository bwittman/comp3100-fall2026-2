package uno.controller;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sends the completed match results to clients.
 */
public class MatchResultsMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String winnerName;
    private final List<Entry> entries;

    public MatchResultsMessage(
            String winnerName,
            List<Entry> entries) {

        this.winnerName = winnerName;
        this.entries = new ArrayList<>(entries);
    }

    public String getWinnerName() {
        return winnerName;
    }

    public List<Entry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    /** One row of the results table. */
    public static class Entry implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;
        private final int rank;
        private final String playerName;
        private final String type;
        private final int cardsLeft;

        public Entry(
                int rank,
                String playerName,
                String type,
                int cardsLeft) {

            this.rank = rank;
            this.playerName = playerName;
            this.type = type;
            this.cardsLeft = cardsLeft;
        }

        public int getRank() {
            return rank;
        }

        public String getPlayerName() {
            return playerName;
        }

        public String getType() {
            return type;
        }

        public int getCardsLeft() {
            return cardsLeft;
        }
    }
}
