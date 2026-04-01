package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Génère un labyrinthe parfait par l'algorithme de Prim aléatoire.
 *
 * Principe :
 *  - La grille est initialement remplie de murs.
 *  - On part d'une cellule impaire aléatoire qu'on creuse.
 *  - On ajoute ses voisins (à distance 2) dans une liste "frontière".
 *  - À chaque étape on tire un voisin frontière au hasard :
 *      · si l'un de ses voisins a déjà été creusé, on abat le mur intermédiaire
 *        et on creuse la cellule frontière, puis on ajoute ses propres voisins.
 *  - Produit des labyrinthes très branchés avec de courtes impasses rayonnant
 *    depuis le centre — texture très différente du DFS et de Kruskal.
 */
public class PrimMazeGenerator implements MazeGenerator {

    private static final int[][] DIRS = {{0, -2}, {0, 2}, {-2, 0}, {2, 0}};

    private final Random random;

    public PrimMazeGenerator()          { this.random = new Random(); }
    public PrimMazeGenerator(long seed) { this.random = new Random(seed); }

    @Override
    public Maze create(int width, int height, int playerCount) {
        int w = toOdd(width);
        int h = toOdd(height);
        Maze maze = new Maze(w, h);

        boolean[][] inMaze    = new boolean[w][h]; // cellules déjà creusées
        List<int[]> frontier  = new ArrayList<>();  // cellules candidates (à distance 2 d'une cellule creusée)

        // Cellule de départ aléatoire (coordonnées impaires)
        int startX = 1 + 2 * random.nextInt((w - 1) / 2);
        int startY = 1 + 2 * random.nextInt((h - 1) / 2);
        carve(maze, inMaze, frontier, startX, startY);

        while (!frontier.isEmpty()) {
            // Tirer une cellule frontière au hasard
            int   idx  = random.nextInt(frontier.size());
            int[] cell = frontier.get(idx);
            frontier.remove(idx);

            int cx = cell[0], cy = cell[1];
            if (inMaze[cx][cy]) continue; // déjà intégrée par un autre chemin

            // Trouver un voisin déjà dans le labyrinthe parmi ses voisins à distance 2
            List<int[]> neighbors = mazeNeighbors(maze, inMaze, cx, cy);
            if (!neighbors.isEmpty()) {
                int[] chosen = neighbors.get(random.nextInt(neighbors.size()));
                // Abattre le mur intermédiaire
                int wallX = (cx + chosen[0]) / 2;
                int wallY = (cy + chosen[1]) / 2;
                maze.getCell(wallX, wallY).setType(CellType.FLOOR);
                carve(maze, inMaze, frontier, cx, cy);
            }
        }

        SpawnMaker.place(maze, playerCount);
        return maze;
    }

    /** Creuse une cellule et ajoute ses voisins non visités à la frontière. */
    private void carve(Maze maze, boolean[][] inMaze, List<int[]> frontier, int x, int y) {
        inMaze[x][y] = true;
        maze.getCell(x, y).setType(CellType.FLOOR);
        for (int[] d : DIRS) {
            int nx = x + d[0], ny = y + d[1];
            if (maze.inBounds(nx, ny) && !inMaze[nx][ny]) {
                frontier.add(new int[]{nx, ny});
            }
        }
    }

    /** Retourne les voisins (à distance 2) de (x,y) qui sont déjà dans le labyrinthe. */
    private List<int[]> mazeNeighbors(Maze maze, boolean[][] inMaze, int x, int y) {
        List<int[]> result = new ArrayList<>();
        for (int[] d : DIRS) {
            int nx = x + d[0], ny = y + d[1];
            if (maze.inBounds(nx, ny) && inMaze[nx][ny]) {
                result.add(new int[]{nx, ny});
            }
        }
        return result;
    }

    /** Force une valeur impaire (nécessaire pour la grille de cellules logiques). */
    private int toOdd(int n) { return n % 2 == 0 ? n + 1 : n; }
}
