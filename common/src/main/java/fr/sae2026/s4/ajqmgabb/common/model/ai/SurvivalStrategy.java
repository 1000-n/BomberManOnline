package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

/**
 * Stratégie survie : fuit les bombes en priorité absolue (handleDanger hérité).
 *
 * Quand la situation est calme :
 *  1. Bombing opportuniste — si un ennemi est en ligne de mire dans la portée
 *     ET qu'une route d'échappement existe → pose une bombe (puis fuit au tick suivant).
 *  2. Sinon → s'éloigne passivement de l'ennemi le plus proche.
 */
public class SurvivalStrategy extends AbstractAIStrategy {

    @Override
    protected Action handleNormal(Player self, GameState state) {
        // 1. Opportunité de bombing : ennemi en ligne de mire + échappatoire garantie
        if (self.getAvailableBombs() > 0 && canEscapeOwnBomb(self, state)) {
            for (Player enemy : state.getEnemies(self)) {
                if (hasLineOfSight(self, enemy, state)) {
                    return Action.PLACE_BOMB;
                }
            }
        }

        // 2. Pas d'opportunité : s'éloigner passivement
        Player nearest = nearest(self, state.getEnemies(self));
        return nearest != null ? moveAwayFrom(self, nearest, state) : Action.IDLE;
    }
}
