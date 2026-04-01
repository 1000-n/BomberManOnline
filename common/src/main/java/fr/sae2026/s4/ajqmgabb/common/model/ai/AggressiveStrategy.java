package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stratégie agressive : fonce sur l'ennemi le plus proche via BFS (contourne les murs),
 * et pose une bombe dès qu'il est adjacent ou sur la même case.
 * Ne surcharge pas handleDanger — la fuite BFS par défaut s'applique.
 */
public class AggressiveStrategy extends AbstractAIStrategy {

    @Override
    protected Action handleNormal(Player self, GameState state) {
        Player target = nearest(self, state.getEnemies(self));
        if (target == null) return Action.IDLE;

        int dist = manhattan(self, target);

        // Même case ou adjacent : poser une bombe si possible
        if (dist <= 1 && self.getAvailableBombs() > 0) return Action.PLACE_BOMB;

        // Même case sans bombe disponible : se dégager dans n'importe quelle direction libre
        // (évite le freeze causé par bfsToward(x,y → x,y) qui retourne IDLE)
        if (dist == 0) return firstFreeDirection(self, state);

        return bfsToward(self, target.getX(), target.getY(), state);
    }

    private Action firstFreeDirection(Player self, GameState state) {
        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);
        for (Action a : dirs) {
            if (canMove(self, a, state)) return a;
        }
        return Action.IDLE;
    }
}
