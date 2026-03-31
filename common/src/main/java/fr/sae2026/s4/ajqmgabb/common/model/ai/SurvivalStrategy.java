package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import java.util.List;

/**
 * Stratégie survie : fuit les bombes en priorité absolue.
 * Si pas en danger, s'éloigne des ennemis passivement.
 */
public class SurvivalStrategy extends AbstractAIStrategy {

    private static final int BOMB_DANGER_RADIUS = 3;

    @Override
    public Action computeAction(Player self, GameState state) {
        if (isInDanger(self, state)) {
            Action flee = fleeDirection(self, state);
            if (flee != Action.IDLE) return flee;
        }

        // Pas en danger immédiat : s'éloigne de l'ennemi le plus proche
        List<Player> enemies = state.getEnemies(self);
        if (!enemies.isEmpty()) {
            Player nearest = enemies.stream()
                    .min((a, b) -> manhattan(self, a) - manhattan(self, b))
                    .orElseThrow();
            return moveAwayFrom(self, nearest, state);
        }

        return Action.IDLE;
    }

    private boolean isInDanger(Player self, GameState state) {
        for (int[] bomb : state.getActiveBombs()) {
            int dist = Math.abs(self.getX() - bomb[0]) + Math.abs(self.getY() - bomb[1]);
            int radius = bomb.length > 2 ? bomb[2] : BOMB_DANGER_RADIUS;
            if (dist <= radius) return true;
        }
        return false;
    }

    private Action fleeDirection(Player self, GameState state) {
        // Cherche la direction qui maximise la distance aux bombes
        Action best = Action.IDLE;
        int bestScore = Integer.MIN_VALUE;

        for (Action a : List.of(Action.MOVE_UP, Action.MOVE_DOWN,
                Action.MOVE_LEFT, Action.MOVE_RIGHT)) {
            int[] d = delta(a);
            int nx = self.getX() + d[0];
            int ny = self.getY() + d[1];
            if (!state.isPassable(nx, ny)) continue;

            int score = minBombDistance(nx, ny, state);
            if (score > bestScore) { bestScore = score; best = a; }
        }
        return best;
    }

    private int minBombDistance(int x, int y, GameState state) {
        int min = Integer.MAX_VALUE;
        for (int[] bomb : state.getActiveBombs()) {
            int dist = Math.abs(x - bomb[0]) + Math.abs(y - bomb[1]);
            if (dist < min) min = dist;
        }
        return min == Integer.MAX_VALUE ? 999 : min;
    }

    private Action moveAwayFrom(Player self, Player enemy, GameState state) {
        Action best = Action.IDLE;
        int bestDist = Integer.MIN_VALUE;

        for (Action a : List.of(Action.MOVE_UP, Action.MOVE_DOWN,
                Action.MOVE_LEFT, Action.MOVE_RIGHT)) {
            int[] d = delta(a);
            int nx = self.getX() + d[0];
            int ny = self.getY() + d[1];
            if (!state.isPassable(nx, ny)) continue;

            int dist = Math.abs(nx - enemy.getX()) + Math.abs(ny - enemy.getY());
            if (dist > bestDist) { bestDist = dist; best = a; }
        }
        return best;
    }


}