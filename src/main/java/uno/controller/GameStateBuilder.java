package uno.controller;

import uno.model.Card;
import uno.model.GameEngine;
import uno.model.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds the game state message that each connected human client receives.
 * Every client gets public information plus only its own hand and
 * playable-card IDs.
 */
final class GameStateBuilder {

    private GameStateBuilder() {
    }

    /**
     * Keeps existing calls working until the controller passes
     * the newly drawn card.
     */
    static Map<Integer, GameStateMessage> buildForClients(
            GameEngine gameEngine,
            Set<String> botIds,
            boolean gameFinished,
            String lastAction) {

        return buildForClients(
                gameEngine,
                botIds,
                gameFinished,
                lastAction,
                null
        );
    }

    /**
     * @param drawnCard the card the current player just drew and may play,
     *                  or null when there is no drawn-card restriction
     * @return client ID to its private game-state message
     */
    static Map<Integer, GameStateMessage> buildForClients(
            GameEngine gameEngine,
            Set<String> botIds,
            boolean gameFinished,
            String lastAction,
            Card drawnCard) {

        Map<Integer, GameStateMessage> states = new LinkedHashMap<>();

        List<Player> players = gameEngine.getPlayers();
        Card top = gameEngine.getTopDiscardCard();
        Player current = gameEngine.getCurrentPlayer();

        if (top == null || gameEngine.getCurrentColor() == null) {
            return states;
        }

        List<String> ids = new ArrayList<>();
        List<String> names = new ArrayList<>();
        List<String> handSizes = new ArrayList<>();

        for (Player player : players) {
            ids.add(player.getId());
            names.add(player.getName());
            handSizes.add(Integer.toString(player.getHandSize()));
        }

        for (Player player : players) {
            boolean humanClient = player.getId().startsWith("client-")
                    && !botIds.contains(player.getId());

            if (humanClient) {
                Integer clientId = null;

                try {
                    clientId = Integer.parseInt(
                            player.getId().substring("client-".length())
                    );
                } catch (NumberFormatException exception) {
                    // Invalid client IDs do not receive a state message.
                }

                if (clientId != null) {
                    List<String> cardIds = new ArrayList<>();
                    List<String> colors = new ArrayList<>();
                    List<String> types = new ArrayList<>();

                    for (Card card : player.getHand()) {
                        cardIds.add(card.getId());
                        colors.add(card.getColor().name());
                        types.add(card.getType().name());
                    }

                    List<String> playableCardIds = getPlayableCardIds(
                            gameEngine,
                            player,
                            gameFinished,
                            drawnCard
                    );

                    states.put(clientId, new GameStateMessage(
                            player.getId(),
                            player.getName(),
                            top.getId(),
                            top.getColor().name(),
                            top.getType().name(),
                            gameEngine.getCurrentColor().name(),
                            players.indexOf(current),
                            ids,
                            handSizes,
                            gameFinished,
                            null,
                            cardIds,
                            colors,
                            types,
                            names,
                            lastAction,
                            gameEngine.getDeckSize(),
                            gameEngine.getTurnDirection(),
                            playableCardIds,
                            drawnCard != null && !playableCardIds.isEmpty()
                    ));
                }
            }
        }

        return states;
    }

    /**
     * Shared by the host display and client message builder so both
     * use the same playable-card checks.
     */
    static List<String> getPlayableCardIds(
            GameEngine gameEngine,
            Player player,
            boolean gameFinished,
            Card drawnCard) {

        List<String> playableCardIds = new ArrayList<>();

        if (gameFinished
                || player == null
                || gameEngine.getCurrentPlayer() != player) {
            return playableCardIds;
        }

        for (Card card : player.getHand()) {
            boolean allowedAfterDrawing =
                    drawnCard == null || card == drawnCard;

            if (allowedAfterDrawing && gameEngine.canPlayCard(card)) {
                playableCardIds.add(card.getId());
            }
        }

        return playableCardIds;
    }
}