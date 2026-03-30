package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Snapshot de l'état de jeu fourni aux stratégies IA.
 * Donne accès à la carte, aux joueurs et aux bombes actives.
 */
public class GameState {

    private final Maze         maze;
    private final List<Player> players;
    private final List<Bomb>   bombs;

    public GameState(Maze maze, List<Player> players, List<Bomb> bombs) {
        this.maze    = maze;
        this.players = players;
        this.bombs   = bombs;
    }

    /** Retourne tous les joueurs vivants sauf self. */
    public List<Player> getEnemies(Player self) {
        return players.stream()
                .filter(p -> p != self && p.isAlive())
                .collect(Collectors.toList());
    }

    /** Retourne true si la case est dans les limites et passable. */
    public boolean isPassable(int x, int y) {
        return maze.inBounds(x, y) && maze.getCell(x, y).isPassable();
    }

    /**
     * Retourne les bombes actives sous forme de tableaux int[3] = {x, y, range}.
     */
    public List<int[]> getActiveBombs() {
        return bombs.stream()
                .filter(b -> !b.hasExploded())
                .map(b -> new int[]{b.getX(), b.getY(), b.getRange()})
                .collect(Collectors.toList());
    }
}