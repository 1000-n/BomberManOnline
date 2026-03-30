package fr.sae2026.s4.ajqmgabb.common.model.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Génère un labyrinthe parfait par fusion aléatoire de chemins (algorithme de Kruskal).
 *
 * Principe :
 *  - Chaque cellule logique (coordonnées impaires) démarre dans sa propre région.
 *  - On mélange tous les murs intérieurs (les cellules paires entre deux cellules impaires).
 *  - Pour chaque mur : si les deux cellules voisines appartiennent à des régions différentes,
 *    on abat le mur et on fusionne les régions (UnionFind).
 *  - Produit des labyrinthes plus "ouverts" avec beaucoup de petites branches.
 */
public class RandomMergeMazeFactory implements MazeFactory {

    private final Random random;

    public RandomMergeMazeFactory() { this.random = new Random(); }
    public RandomMergeMazeFactory(long seed) { this.random = new Random(seed); }

    @Override
    public Maze create(int width, int height) {
        int w = toOdd(width);
        int h = toOdd(height);
        Maze maze = new Maze(w, h);

        // Creuser toutes les cellules logiques (impaires)
        int cols = (w - 1) / 2;
        int rows = (h - 1) / 2;
        for (int cy = 0; cy < rows; cy++)
            for (int cx = 0; cx < cols; cx++)
                maze.getCell(1 + cx*2, 1 + cy*2).setType(CellType.FLOOR);

        // Initialiser UnionFind : cellule logique (cx, cy) → index cy*cols + cx
        UnionFind uf = new UnionFind(cols * rows);

        // Lister tous les murs intérieurs
        List<int[]> walls = new ArrayList<>();
        for (int cy = 0; cy < rows; cy++) {
            for (int cx = 0; cx < cols; cx++) {
                // Mur vers la droite
                if (cx + 1 < cols)
                    walls.add(new int[]{cx, cy, cx+1, cy, 1+cx*2+1, 1+cy*2});
                // Mur vers le bas
                if (cy + 1 < rows)
                    walls.add(new int[]{cx, cy, cx, cy+1, 1+cx*2, 1+cy*2+1});
            }
        }
        Collections.shuffle(walls, random);

        for (int[] wall : walls) {
            int a = wall[1] * cols + wall[0];
            int b = wall[3] * cols + wall[2];
            if (uf.union(a, b)) {
                // Abattre le mur intermédiaire
                maze.getCell(wall[4], wall[5]).setType(CellType.FLOOR);
            }
        }

        placeSpawns(maze, w, h);
        return maze;
    }

    private void placeSpawns(Maze maze, int w, int h) {
        int[][] corners = {{1,1},{w-2,1},{1,h-2},{w-2,h-2}};
        for (int[] c : corners)
            maze.getCell(c[0], c[1]).setType(CellType.SPAWN);
    }

    private int toOdd(int n) { return n % 2 == 0 ? n + 1 : n; }
}