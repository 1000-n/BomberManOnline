package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

/**
 * Contract for all AI decision-making strategies.
 * <p>
 * Implementations define how an AI-controlled player behaves each game tick.
 * This interface is the core of the <b>Strategy</b> pattern used in {@link AIPlayer}.
 * </p>
 */
public interface AIStrategy {

    /**
     * Computes the action the AI should perform this tick based on the current game state.
     *
     * @param player the AI-controlled player
     * @param state  the current game state snapshot
     * @return the action to execute this tick
     */
    Action computeAction(Player player, GameState state);
}
