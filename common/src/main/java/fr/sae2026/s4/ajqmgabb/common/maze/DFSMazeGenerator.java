package fr.sae2026.s4.ajqmgabb.common.maze;

import fr.sae2026.s4.ajqmgabb.common.model.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.Maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Génère un labyrinthe parfait par <b>exploration exhaustive (DFS)</b>.
 *
 * <p>Algorithme :</p>
 * <ol>
 *   <li>Partir d'une case logique aléatoire, la marquer visitée.</li>
 *   <li>Choisir aléatoirement un voisin non visité.</li>
 *   <li>Supprimer le mur entre la case courante et ce voisin.</li>
 *   <li>Se déplacer vers ce voisin et recommencer.</li>
 *   <li>Si aucun voisin non visité : revenir en arrière (backtrack).</li>
 * </ol>
 *
 * <p>La grille physique est de taille {@code (2*cols-1) x (2*rows-1)} :
 * les cases logiques occupent les positions (paires, paires),
 * les murs séparateurs occupent les positions intermédiaires.</p>
 */
public class DFSMazeGenerator implements MazeGenerator {

    private static final int[][] DIRECTIONS = {{0, -2}, {0, 2}, {-2, 0}, {2, 0}};  // haut, bas, gauche, droite
    private final Random random;

    public DFSMazeGenerator() { this(new Random()); }
    public DFSMazeGenerator(long seed) { this(new Random(seed)); }
    private DFSMazeGenerator(Random random) { this.random = random; }

    @Override
    public Maze generate(int logicalCols, int logicalRows) {
        int physW = 2 * logicalCols - 1;
        int physH = 2 * logicalRows - 1;
        Maze maze = new Maze(physW, physH);

        // Ouvrir les cases logiques (positions paires)
        for (int row = 0; row < physH; row += 2) {
            for (int col = 0; col < physW; col += 2) {
                maze.setCell(col, row, CellType.FLOOR);
            }
        }

        boolean[][] visited = new boolean[logicalRows][logicalCols];
        Deque<int[]> stack = new ArrayDeque<>();

        int startCol = 0, startRow = 0;
        visited[startRow][startCol] = true;
        stack.push(new int[]{startCol, startRow});

        while (!stack.isEmpty()) {
            int[] current = stack.peek();
            int col = current[0], row = current[1];

            List<int[]> neighbors = unvisitedNeighbors(col, row, logicalCols, logicalRows, visited);
            if (neighbors.isEmpty()) {
                stack.pop();
                continue;
            }

            int[] next = neighbors.get(random.nextInt(neighbors.size()));
            int nc = next[0], nr = next[1];

            // Supprimer le mur entre (col,row) et (nc,nr) dans la grille physique
            int wallCol = col + (nc - col) / 2;
            int wallRow = row + (nr - row) / 2;
            maze.setCell(wallCol * 2 - (wallCol == col ? 0 : 1), wallRow * 2 - (wallRow == row ? 0 : 1), CellType.FLOOR);
            // Calcul simplifié : le mur est à la moyenne des positions physiques
            int physWallCol = col * 2 + (nc - col);
            int physWallRow = row * 2 + (nr - row);
            maze.setCell(physWallCol, physWallRow, CellType.FLOOR);

            visited[nr][nc] = true;
            stack.push(new int[]{nc, nr});
        }

        return maze;
    }

    private List<int[]> unvisitedNeighbors(int col, int row, int cols, int rows, boolean[][] visited) {
        List<int[]> result = new ArrayList<>();
        for (int[] d : DIRECTIONS) {
            int nc = col + d[0] / 2;
            int nr = row + d[1] / 2;
            if (nc >= 0 && nc < cols && nr >= 0 && nr < rows && !visited[nr][nc]) {
                result.add(new int[]{nc, nr});
            }
        }
        Collections.shuffle(result, random);
        return result;
    }
}
