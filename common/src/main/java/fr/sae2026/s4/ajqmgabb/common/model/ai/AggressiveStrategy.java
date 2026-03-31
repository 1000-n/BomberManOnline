package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import java.util.List;

/**
 * Stratégie agressive : fonce sur l'ennemi le plus proche et pose une bombe dès
 * qu'il est adjacent. Ne tient pas compte du danger pour elle-même.
 */
public class AggressiveStrategy extends AbstractAIStrategy {

    @Override
    public Action computeAction(Player self, GameState state) {
        List<Player> enemies = state.getEnemies(self);
        if (enemies.isEmpty()) return Action.IDLE;

        Player target = nearest(self, enemies);

        if (isAdjacent(self, target) && self.getAvailableBombs() > 0)
            return Action.PLACE_BOMB;

        return moveToward(self, target, state);
    }

    private Action moveToward(Player self, Player target, GameState state) {
        int dx = target.getX() - self.getX();
        int dy = target.getY() - self.getY();

        // Priorité à l'axe avec le plus grand écart
        if (Math.abs(dx) >= Math.abs(dy)) {
            Action a = dx > 0 ? Action.MOVE_RIGHT : Action.MOVE_LEFT;
            if (canMove(self, a, state)) return a;
        } else {
            Action a = dy > 0 ? Action.MOVE_DOWN : Action.MOVE_UP;
            if (canMove(self, a, state)) return a;
        }

        // Axe secondaire si le principal est bloqué
        if (Math.abs(dy) > 0) {
            Action a = dy > 0 ? Action.MOVE_DOWN : Action.MOVE_UP;
            if (canMove(self, a, state)) return a;
        }
        if (Math.abs(dx) > 0) {
            Action a = dx > 0 ? Action.MOVE_RIGHT : Action.MOVE_LEFT;
            if (canMove(self, a, state)) return a;
        }

        return Action.IDLE;
    }

    private boolean canMove(Player self, Action action, GameState state) {
        int[] delta = delta(action);
        return state.isPassable(self.getX() + delta[0], self.getY() + delta[1]);
    }

    private boolean isAdjacent(Player a, Player b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY()) == 1;
    }

    private Player nearest(Player self, List<Player> enemies) {
        return enemies.stream()
                .min((a, b) -> manhattan(self, a) - manhattan(self, b))
                .orElseThrow();
    }

}
