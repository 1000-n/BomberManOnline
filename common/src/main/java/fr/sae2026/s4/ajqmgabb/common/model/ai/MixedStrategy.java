package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

/**
 * Stratégie mixte : se comporte comme SurvivalStrategy par défaut,
 * mais bascule en AggressiveStrategy dès qu'un ennemi entre dans le
 * rayon d'agression (aggressiveThreshold cases de distance Manhattan).
 *
 * Priorité absolue : fuir une bombe, même si un ennemi est proche.
 */
public class MixedStrategy  extends AbstractAIStrategy {

    private static final int DEFAULT_THRESHOLD = 4;
    private static final int BOMB_DANGER_RADIUS = 3;

    private final int aggressiveThreshold;
    private final AggressiveStrategy aggressive = new AggressiveStrategy();
    private final SurvivalStrategy   survival   = new SurvivalStrategy();

    public MixedStrategy() { this.aggressiveThreshold = DEFAULT_THRESHOLD; }
    public MixedStrategy(int aggressiveThreshold) {
        this.aggressiveThreshold = aggressiveThreshold;
    }

    @Override
    public Action computeAction(Player self, GameState state) {
        // 1. Danger bombe → survie absolue
        if (isInDanger(self, state))
            return survival.computeAction(self, state);

        // 2. Ennemi proche → agression
        Player nearest = nearestEnemy(self, state);
        if (nearest != null && manhattan(self, nearest) <= aggressiveThreshold)
            return aggressive.computeAction(self, state);

        // 3. Sinon → survie passive (s'éloigne)
        return survival.computeAction(self, state);
    }

    private boolean isInDanger(Player self, GameState state) {
        for (int[] bomb : state.getActiveBombs()) {
            int dist = Math.abs(self.getX() - bomb[0]) + Math.abs(self.getY() - bomb[1]);
            int radius = bomb.length > 2 ? bomb[2] : BOMB_DANGER_RADIUS;
            if (dist <= radius) return true;
        }
        return false;
    }

    private Player nearestEnemy(Player self, GameState state) {
        return state.getEnemies(self).stream()
                .min((a, b) -> manhattan(self, a) - manhattan(self, b))
                .orElse(null);
    }

}
