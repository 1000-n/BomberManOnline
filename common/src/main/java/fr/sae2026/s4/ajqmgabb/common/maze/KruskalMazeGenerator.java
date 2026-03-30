package fr.sae2026.s4.ajqmgabb.common.maze;

import fr.sae2026.s4.ajqmgabb.common.model.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.Maze;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Génère un labyrinthe parfait par <b>fusion aléatoire de chemin (Kruskal / Union-Find)</b>.
 *
 * <p>Algorithme :</p>
 * <ol>
 *   <li>Créer un ensemble disjoint (Union-Find) — chaque case logique dans son propre ensemble.</li>
 *   <li>Lister tous les murs internes (séparant deux cases logiques adjacentes).</li>
 *   <li>Mélanger la liste de murs aléatoirement.</li>
 *   <li>Pour chaque mur : si les deux cases séparées sont dans des ensembles différents,
 *       supprimer le mur et fusionner les ensembles.</li>
 * </ol>
 */
public class KruskalMazeGenerator implements MazeGenerator {

    private final Random random;

    public KruskalMazeGenerator() { this(new Random()); }
    public KruskalMazeGenerator(long seed) { this(new Random(seed)); }
    private KruskalMazeGenerator(Random random) { this.random = random; }

    @Override
    public Maze generate(int logicalCols, int logicalRows) {
        int physW = 2 * logicalCols - 1;
        int physH = 2 * logicalRows - 1;
        Maze maze = new Maze(physW, physH);

        // Ouvrir les cases logiques
        for (int row = 0; row < physH; row += 2) {
            for (int col = 0; col < physW; col += 2) {
                maze.setCell(col, row, CellType.FLOOR);
            }
        }

        // Union-Find : id logique = row * logicalCols + col
        int total = logicalCols * logicalRows;
        int[] parent = new int[total];
        int[] rank = new int[total];
        for (int i = 0; i < total; i++) parent[i] = i;

        // Lister tous les murs internes (entre cases logiques adjacentes)
        List<int[]> walls = new ArrayList<>(); // {physWallCol, physWallRow, cellA, cellB}
        for (int lr = 0; lr < logicalRows; lr++) {
            for (int lc = 0; lc < logicalCols; lc++) {
                if (lc + 1 < logicalCols) { // mur horizontal (droite)
                    walls.add(new int[]{lc * 2 + 1, lr * 2, lr * logicalCols + lc, lr * logicalCols + lc + 1});
                }
                if (lr + 1 < logicalRows) { // mur vertical (bas)
                    walls.add(new int[]{lc * 2, lr * 2 + 1, lr * logicalCols + lc, (lr + 1) * logicalCols + lc});
                }
            }
        }
        Collections.shuffle(walls, random);

        for (int[] wall : walls) {
            int a = wall[2], b = wall[3];
            if (find(parent, a) != find(parent, b)) {
                maze.setCell(wall[0], wall[1], CellType.FLOOR);
                union(parent, rank, a, b);
            }
        }

        return maze;
    }

    private int find(int[] parent, int x) {
        if (parent[x] != x) parent[x] = find(parent, parent[x]);
        return parent[x];
    }

    private void union(int[] parent, int[] rank, int a, int b) {
        int ra = find(parent, a), rb = find(parent, b);
        if (rank[ra] < rank[rb]) { int tmp = ra; ra = rb; rb = tmp; }
        parent[rb] = ra;
        if (rank[ra] == rank[rb]) rank[ra]++;
    }
}
