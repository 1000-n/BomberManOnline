package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Aggressive AI strategy: charges toward the nearest enemy via BFS (navigating around walls)
 * and places a bomb as soon as the target is adjacent or on the same cell.
 * Does not override {@link #handleDanger} — the default BFS flee behaviour applies.
 */
public class AggressiveStrategy extends AbstractAIStrategy {

    /**
     * Pursues the nearest enemy and places a bomb when in range.
     * <p>
     * <ul>
     *   <li>If on the same cell or adjacent and a bomb is available: place a bomb.</li>
     *   <li>If on the same cell but no bomb is available: move to any free adjacent cell
     *       to avoid freezing (since {@code bfsToward} returns IDLE when already at the target).</li>
     *   <li>Otherwise: move one step toward the target via BFS.</li>
     * </ul>
     * </p>
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return the action to perform this tick
     */
    @Override
    protected Action handleNormal(Player self, GameState state) {
        Player target = nearest(self, state.getEnemies(self));
        if (target == null) return Action.IDLE;

        int dist = manhattan(self, target);

        if (dist <= 1 && self.getAvailableBombs() > 0) return Action.PLACE_BOMB;

        // On the same cell but no bomb available: step away to avoid freezing
        // (bfsToward returns IDLE when origin == destination)
        if (dist == 0) return RandomFreeDirection(self, state);

        return bfsToward(self, target.getX(), target.getY(), state);
    }

    /**
     * Returns a random free cardinal direction the AI can move to.
     * Used as a last resort when the AI is stuck on the same cell as its target.
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return a passable movement action, or {@link Action#IDLE} if completely blocked
     */
    private Action RandomFreeDirection(Player self, GameState state) {
        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);
        for (Action a : dirs) {
            if (canMove(self, a, state)) return a;
        }
        return Action.IDLE;
    }
}