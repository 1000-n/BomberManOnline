package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Snapshot de l'état du jeu transmis aux stratégies IA à chaque tick.
 * Contient tout ce dont une IA a besoin pour décider : labyrinthe, joueurs, bombes.
 */
public class GameState {

    /** Représentation typée d'une bombe active (remplace int[]). */
    public record BombInfo(int x, int y, int range) {}

    private final Maze         maze;
    private final List<Player> players;
    private final List<Bomb>   bombs;

    public GameState(Maze maze, List<Player> players, List<Bomb> bombs) {
        this.maze    = maze;
        this.players = players;
        this.bombs   = bombs;
    }

    /** Retourne tous les joueurs vivants sauf {@code self}. */
    public List<Player> getEnemies(Player self) {
        return players.stream()
                .filter(p -> p != self && p.isAlive())
                .collect(Collectors.toList());
    }

    /** Retourne les bombes actives sous forme de {@link BombInfo}. */
    public List<BombInfo> getActiveBombs() {
        return bombs.stream()
                .filter(b -> !b.hasExploded())
                .map(b -> new BombInfo(b.getX(), b.getY(), b.getRange()))
                .toList();
    }

    /** Vérifie si la case (x, y) est franchissable (pas de mur ni de bombe). */
    public boolean isPassable(int x, int y) {
        if (!maze.inBounds(x, y)) return false;
        if (!maze.getCell(x, y).isPassable()) return false;
        for (Bomb b : bombs) {
            if (!b.hasExploded() && b.getX() == x && b.getY() == y) return false;
        }
        return true;
    }

    /**
     * Idem, avec vérification de collision joueur-joueur.
     * {@code self} est exclu du test pour ne pas se bloquer soi-même.
     * À utiliser dans le BFS pour les cases intermédiaires (pas la case cible).
     */
    public boolean isPassable(int x, int y, Player self) {
        if (!isPassable(x, y)) return false;
        for (Player p : players) {
            if (p != self && p.isAlive() && p.getX() == x && p.getY() == y) return false;
        }
        return true;
    }

    public Maze         getMaze()    { return maze; }
    public List<Player> getPlayers() { return players; }
    public List<Bomb>   getBombs()   { return bombs; }
}
