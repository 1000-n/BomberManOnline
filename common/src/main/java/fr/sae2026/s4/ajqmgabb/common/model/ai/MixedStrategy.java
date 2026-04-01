package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

/**
 * Stratégie mixte : bascule entre deux stratégies selon la distance à l'ennemi.
 * La fuite des bombes est gérée par handleDanger (hérité).
 *
 * Amélioration clé : avant tout placement de bombe délégué à la stratégie
 * "proche", vérifie qu'une route d'échappement existe. Si ce n'est pas le cas,
 * se rapproche de l'ennemi plutôt que de se suicider dans un couloir étroit.
 */
public class MixedStrategy extends AbstractAIStrategy {

    private static final int DEFAULT_THRESHOLD = 5;

    private final AIStrategy whenClose;
    private final AIStrategy whenSafe;
    private final int        threshold;

    /** Comportement par défaut : agresse si ennemi à ≤ 5 cases, survie sinon. */
    public MixedStrategy() {
        this(new AggressiveStrategy(), new SurvivalStrategy(), DEFAULT_THRESHOLD);
    }

    /** Personnalise la stratégie "proche" et le seuil ; conserve SurvivalStrategy en mode calme. */
    public MixedStrategy(AIStrategy whenClose, int threshold) {
        this(whenClose, new SurvivalStrategy(), threshold);
    }

    /** Contrôle total sur les deux stratégies et le seuil de déclenchement. */
    public MixedStrategy(AIStrategy whenClose, AIStrategy whenSafe, int threshold) {
        this.whenClose = whenClose;
        this.whenSafe  = whenSafe;
        this.threshold = threshold;
    }

    @Override
    protected Action handleNormal(Player self, GameState state) {
        Player nearest = nearest(self, state.getEnemies(self));
        if (nearest == null) return Action.IDLE;

        if (manhattan(self, nearest) <= threshold) {
            Action action = whenClose.computeAction(self, state);
            // Si la stratégie veut poser une bombe, vérifier qu'on peut s'échapper
            if (action == Action.PLACE_BOMB && !canEscapeOwnBomb(self, state)) {
                // Pas d'échappatoire ici → se repositionner vers l'ennemi
                // (on cherche une case adjacente à lui depuis laquelle on pourra fuir)
                return bfsToward(self, nearest.getX(), nearest.getY(), state);
            }
            return action;
        }

        return whenSafe.computeAction(self, state);
    }
}
