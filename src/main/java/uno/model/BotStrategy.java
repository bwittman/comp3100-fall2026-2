package uno.model;

/**
 * Defines how an AI player takes its turn.
 */
public interface BotStrategy {
    void takeTurn(GameEngine game, Player bot);
}
