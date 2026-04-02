package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

/**
 * Mixed AI strategy: switches between two sub-strategies depending on the distance to the nearest enemy.
 * <p>
 * Bomb evasion is handled by the inherited {@link #handleDanger} method.
 * </p>
 * <p>
 * Key safety improvement: before executing a {@link Action#PLACE_BOMB} action delegated
 * to the close-range strategy, this class verifies that an escape route exists.
 * If not, the AI repositions toward the enemy instead of suiciding in a narrow corridor.
 * </p>
 */
public class MixedStrategy extends AbstractAIStrategy {

    /** Default Manhattan distance threshold below which the aggressive strategy activates. */
    private static final int DEFAULT_THRESHOLD = 5;

    /** Strategy used when the nearest enemy is within {@link #threshold} cells. */
    private final AIStrategy whenClose;

    /** Strategy used when no enemy is within {@link #threshold} cells. */
    private final AIStrategy whenSafe;

    /** Distance threshold (in Manhattan distance) that triggers the switch between strategies. */
    private final int threshold;

    /**
     * Default behaviour: aggressive when an enemy is within 5 cells, survival-oriented otherwise.
     */
    public MixedStrategy() {
        this(new AggressiveStrategy(), new SurvivalStrategy(), DEFAULT_THRESHOLD);
    }

    /**
     * Customises the close-range strategy and the threshold; uses {@link SurvivalStrategy} in calm mode.
     *
     * @param whenClose the strategy to apply when an enemy is within range
     * @param threshold the Manhattan distance threshold for switching strategies
     */
    public MixedStrategy(AIStrategy whenClose, int threshold) {
        this(whenClose, new SurvivalStrategy(), threshold);
    }

    /**
     * Full control over both sub-strategies and the switch threshold.
     *
     * @param whenClose the strategy to apply when an enemy is within range
     * @param whenSafe  the strategy to apply when no enemy is nearby
     * @param threshold the Manhattan distance threshold for switching strategies
     */
    public MixedStrategy(AIStrategy whenClose, AIStrategy whenSafe, int threshold) {
        this.whenClose = whenClose;
        this.whenSafe  = whenSafe;
        this.threshold = threshold;
    }

    /**
     * Delegates to {@link #whenClose} or {@link #whenSafe} based on the distance to the nearest enemy.
     * <p>
     * If the close-range strategy wants to place a bomb but no escape route exists,
     * the AI repositions toward the enemy instead to find a safer bombing position.
     * </p>
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return the action chosen by the active sub-strategy
     */
    @Override
    protected Action handleNormal(Player self, GameState state) {
        Player nearest = nearest(self, state.getEnemies(self));
        if (nearest == null) return Action.IDLE;

        if (manhattan(self, nearest) <= threshold) {
            Action action = whenClose.computeAction(self, state);
            // If the sub-strategy wants to place a bomb, ensure an escape route exists first
            if (action == Action.PLACE_BOMB && !canEscapeOwnBomb(self, state)) {
                // No escape from here — reposition closer to the enemy
                // to find a cell from which fleeing after bombing is possible
                return bfsToward(self, nearest.getX(), nearest.getY(), state);
            }
            return action;
        }

        return whenSafe.computeAction(self, state);
    }
}