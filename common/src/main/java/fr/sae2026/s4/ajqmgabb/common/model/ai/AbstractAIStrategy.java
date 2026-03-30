package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

public abstract class AbstractAIStrategy implements AIStrategy {

    protected int manhattan(Player a, Player b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
    }

    protected int[] delta(Action action) {
        return switch (action) {
            case MOVE_UP    -> new int[]{0, -1};
            case MOVE_DOWN  -> new int[]{0,  1};
            case MOVE_LEFT  -> new int[]{-1, 0};
            case MOVE_RIGHT -> new int[]{1,  0};
            default         -> new int[]{0,  0};
        };
    }
}
