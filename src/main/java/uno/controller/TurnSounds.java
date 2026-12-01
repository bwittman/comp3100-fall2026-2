package uno.controller;

import uno.SoundEffects;

/**
 * Plays the card and turn sounds by comparing each new game state
 * with the one before it. One instance is used per match.
 */
final class TurnSounds {

    private String previousDiscardId;
    private int previousHandSize = -1;
    private boolean wasMyTurn;

    /**
     * Plays a sound when the top card changed, the local hand grew,
     * or the local player's turn just started.
     */
    void update(String discardId, int handSize, boolean myTurn) {
        if (previousDiscardId != null && discardId != null
                && !previousDiscardId.equals(discardId)) {
            SoundEffects.play(SoundEffects.Effect.PLAY_CARD);
        }

        if (previousHandSize >= 0 && handSize > previousHandSize) {
            SoundEffects.play(SoundEffects.Effect.DRAW_CARD);
        }

        if (myTurn && !wasMyTurn) {
            SoundEffects.play(SoundEffects.Effect.YOUR_TURN);
        }

        previousDiscardId = discardId;
        previousHandSize = handSize;
        wasMyTurn = myTurn;
    }
}
