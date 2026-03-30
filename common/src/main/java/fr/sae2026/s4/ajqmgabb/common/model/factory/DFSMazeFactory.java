package fr.sae2026.s4.ajqmgabb.common.model.factory;


import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Génère un labyrinthe parfait par exploration exhaustive (DFS / recursive backtracker).
 *
 * Principe :
 *  - La grille est initialement remplie de murs.
 *  - On part d'une cellule impaire (cellules "logiques" aux coordonnées impaires).
 *  - On creuse récursivement en choisissant un voisin non visité au hasard,
 *    en abattant le mur intermédiaire.
 *  - Produit des labyrinthes avec de longs couloirs sinueux.
 */
public class DFSMazeFactory implements MazeFactory {

    private static final int[][] DIRS = {{0,-2},{0,2},{-2,0},{2,0}};

    private final Random random;

    public DFSMazeFactory() { this.random = new Random(); }
    public DFSMazeFactory(long seed) { this.random = new Random(seed); }

    @Override
    public Maze create(int width, int height) {
        int w = toOdd(width);
        int h = toOdd(height);
        Maze maze = new Maze(w, h);

        boolean[][] visited = new boolean[w][h];
        dfs(maze, visited, 1, 1);
        placeSpawns(maze, w, h);
        return maze;
    }

    private void dfs(Maze maze, boolean[][] visited, int x, int y) {
        visited[x][y] = true;
        maze.getCell(x, y).setType(CellType.FLOOR);

        List<int[]> dirs = shuffledDirs();
        for (int[] d : dirs) {
            int nx = x + d[0];
            int ny = y + d[1];
            if (maze.inBounds(nx, ny) && !visited[nx][ny]) {
                // Abattre le mur intermédiaire
                maze.getCell(x + d[0]/2, y + d[1]/2).setType(CellType.FLOOR);
                dfs(maze, visited, nx, ny);
            }
        }
    }

    private List<int[]> shuffledDirs() {
        List<int[]> dirs = new ArrayList<>(List.of(DIRS));
        Collections.shuffle(dirs, random);
        return dirs;
    }

    private void placeSpawns(Maze maze, int w, int h) {
        int[][] corners = {{1,1},{w-2,1},{1,h-2},{w-2,h-2}};
        for (int[] c : corners)
            maze.getCell(c[0], c[1]).setType(CellType.SPAWN);
    }

    /** Force une valeur impaire (nécessaire pour la grille de cellules logiques). */
    private int toOdd(int n) { return n % 2 == 0 ? n + 1 : n; }
}