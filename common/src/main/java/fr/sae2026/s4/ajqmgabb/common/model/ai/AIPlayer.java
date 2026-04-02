package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

/**
 * Represents an AI-controlled player in the game.
 * <p>
 * Implements the <b>Strategy</b> design pattern: the {@link AIStrategy} can be swapped
 * at runtime via {@link #setStrategy}, allowing the AI's behaviour to change dynamically
 * </p>
 */
public class AIPlayer {

    /** The current strategy used to compute the AI's actions. */
    private AIStrategy strategy;

    /** The underlying player entity controlled by this AI. */
    private final Player player;

    /**
     * Constructs a new {@code AIPlayer} with the given strategy and player entity.
     *
     * @param strategy the initial AI strategy to use
     * @param player   the player entity this AI controls
     */
    public AIPlayer(AIStrategy strategy, Player player) {
        this.strategy = strategy;
        this.player = player;
    }

    /**
     * Replaces the current AI strategy with a new one.
     *
     * @param strategy the new strategy to apply
     */
    public void setStrategy(AIStrategy strategy) {
        this.strategy = strategy;
    }

    /**
     * Returns the player entity controlled by this AI.
     *
     * @return the associated {@link Player}
     */
    public Player getPlayer() {
        return this.player;
    }

    /**
     * Computes and returns the action the AI should perform this tick,
     * delegating to the current strategy.
     *
     * @param state the current game state snapshot
     * @return the action chosen by the strategy
     */
    public Action act(GameState state) {
        return strategy.computeAction(player, state);
    }
}