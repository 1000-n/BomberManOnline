package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

public class AIPlayer {
    private AIStrategy strategy;
    private final Player player;

    public AIPlayer(AIStrategy strategy, Player player){
        this.strategy = strategy;
        this.player = player;
    }

    public void setStrategy(AIStrategy strategy) {
        this.strategy = strategy;
    }

    public Player getPlayer(){
        return this.player;
    }

    public Action act(GameState state){
        return strategy.computeAction(player, state);
    }
}
