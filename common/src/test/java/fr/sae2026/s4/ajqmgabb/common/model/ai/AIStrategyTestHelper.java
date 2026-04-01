package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.List;

/**
 * Utilitaires partagés par les tests de stratégies IA.
 *
 * Convention de construction des labyrinthes-couloir :
 *   - toutes les cases WALL par défaut
 *   - une rangée horizontale ouverte (FLOOR) de x=1 à x=w-2
 *
 * Cela garantit qu'il n'existe qu'un seul chemin → les assertions
 * sur la direction sont déterministes.
 */
class AIStrategyTestHelper {

    /** Labyrinthe entièrement ouvert (toutes les cases = FLOOR). */
    static Maze openMaze(int w, int h) {
        Maze maze = new Maze(w, h);
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                maze.getCell(x, y).setType(CellType.FLOOR);
        return maze;
    }

    /**
     * Couloir horizontal : seule la ligne {@code corridorY} est ouverte.
     * Cases accessibles : (1, corridorY) … (w-2, corridorY).
     */
    static Maze corridorMaze(int w, int h, int corridorY) {
        Maze maze = new Maze(w, h);
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        for (int x = 1; x < w - 1; x++)
            maze.getCell(x, corridorY).setType(CellType.FLOOR);
        return maze;
    }

    /** Couloir vertical : seule la colonne {@code corridorX} est ouverte. */
    static Maze verticalCorridorMaze(int w, int h, int corridorX) {
        Maze maze = new Maze(w, h);
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        for (int y = 1; y < h - 1; y++)
            maze.getCell(corridorX, y).setType(CellType.FLOOR);
        return maze;
    }

    /** Construit un GameState simple sans bombes. */
    static GameState state(Maze maze, Player... players) {
        return new GameState(maze, List.of(players), List.of());
    }

    /** Construit un GameState avec des bombes actives. */
    static GameState stateWithBombs(Maze maze, List<Player> players, List<Bomb> bombs) {
        return new GameState(maze, players, bombs);
    }

    /** Crée un joueur avec les paramètres par défaut à la position donnée. */
    static Player player(int id, int x, int y) {
        return new Player(id, x, y);
    }

    /** Crée un joueur avec bombRange personnalisé. */
    static Player playerWithRange(int id, int x, int y, int bombRange) {
        return new Player(id, x, y, 3, 3, bombRange, 1000L);
    }
}
