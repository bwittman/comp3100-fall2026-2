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
 * Every client gets the public information plus only its own hand.
 */
final class GameStateBuilder {

    private GameStateBuilder() {
    }

    /**
     * @return client ID to the message for that client; empty if the game
     *         has no top card yet. AI players and the host get no message.
     */
    static Map<Integer, GameStateMessage> buildForClients(
            GameEngine gameEngine,
            Set<String> botIds,
            boolean gameFinished,
            String lastAction) {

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
            // Only connected human clients receive a message.
            if (!player.getId().startsWith("client-")
                    || botIds.contains(player.getId())) {
                continue;
            }

            int clientId;

            try {
                clientId = Integer.parseInt(
                        player.getId().substring("client-".length())
                );
            } catch (NumberFormatException exception) {
                continue;
            }

            List<String> cardIds = new ArrayList<>();
            List<String> colors = new ArrayList<>();
            List<String> types = new ArrayList<>();

            for (Card card : player.getHand()) {
                cardIds.add(card.getId());
                colors.add(card.getColor().name());
                types.add(card.getType().name());
            }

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
                    gameEngine.getTurnDirection()
            ));
        }

        return states;
    }
}