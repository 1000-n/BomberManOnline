package model.ai;

public interface AIStrategy {

    public Action computeAction(Player player, GameState state);
}
