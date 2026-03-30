package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

public interface AIStrategy {

    Action computeAction(Player player, GameState state);
}
