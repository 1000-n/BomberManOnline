package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

/**
 * Survival AI strategy: prioritises staying alive above all else.
 * <p>
 * Bomb evasion is handled by the inherited {@link #handleDanger} method.
 * </p>
 * <p>
 * When the situation is calm, the strategy proceeds in two steps:
 * <ol>
 *   <li><b>Opportunistic bombing</b> — if an enemy is in direct line of sight within bomb range
 *       and an escape route is guaranteed, place a bomb (then flee on the next tick).</li>
 *   <li><b>Passive retreat</b> — if no bombing opportunity exists, move away from the nearest enemy.</li>
 * </ol>
 * </p>
 */
public class SurvivalStrategy extends AbstractAIStrategy {

    /**
     * Applies the survival strategy when no immediate bomb threat is detected.
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return the action chosen by the survival strategy
     */
    @Override
    protected Action handleNormal(Player self, GameState state) {
        // 1. Bombing opportunity: enemy in line of sight and a safe escape route exists
        if (self.getAvailableBombs() > 0 && canEscapeOwnBomb(self, state)) {
            for (Player enemy : state.getEnemies(self)) {
                if (hasLineOfSight(self, enemy, state)) {
                    return Action.PLACE_BOMB;
                }
            }
        }

        // 2. No opportunity: passively retreat from the nearest enemy
        Player nearest = nearest(self, state.getEnemies(self));
        return nearest != null ? moveAwayFrom(self, nearest, state) : Action.IDLE;
    }
}