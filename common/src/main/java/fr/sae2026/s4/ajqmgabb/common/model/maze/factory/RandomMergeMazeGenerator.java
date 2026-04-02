package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Generates a perfect maze using randomised path merging (Kruskal's algorithm).
 * <p>
 * Algorithm overview:
 * <ul>
 *   <li>Each logical cell (odd coordinates) starts in its own region.</li>
 *   <li>All interior walls (even-coordinate cells between two odd-coordinate cells) are shuffled.</li>
 *   <li>For each wall: if the two neighbouring cells belong to different regions,
 *       the wall is removed and the regions are merged using a Union-Find structure.</li>
 * </ul>
 * </p>
 * <p>
 * Produces more "open" mazes with many small branches, distinct from DFS and Prim textures.
 * </p>
 */
public class RandomMergeMazeGenerator implements MazeGenerator {

    /** Random number generator used to shuffle the wall list. */
    private final Random random;

    /**
     * Constructs a generator with a random seed.
     */
    public RandomMergeMazeGenerator() { this.random = new Random(); }


    /**
     * Generates a perfect maze using Kruskal's randomised algorithm.
     * Width and height are adjusted to the nearest odd value to ensure
     * the logical cell grid aligns correctly with the wall grid.
     *
     * @param width       the desired maze width in cells
     * @param height      the desired maze height in cells
     * @param playerCount the number of spawn points to place
     * @return a fully generated {@link Maze}
     */
    @Override
    public Maze create(int width, int height, int playerCount) {
        int w = toOdd(width);
        int h = toOdd(height);
        Maze maze = new Maze(w, h);

        // Carve all logical cells (odd-coordinate cells)
        int cols = (w - 1) / 2;
        int rows = (h - 1) / 2;
        for (int cy = 0; cy < rows; cy++)
            for (int cx = 0; cx < cols; cx++)
                maze.getCell(1 + cx * 2, 1 + cy * 2).setType(CellType.FLOOR);

        // Each logical cell (cx, cy) maps to index cy*cols + cx in the Union-Find
        UnionFind uf = new UnionFind(cols * rows);

        // Collect all interior walls as [cellAx, cellAy, cellBx, cellBy, wallX, wallY]
        List<int[]> walls = new ArrayList<>();
        for (int cy = 0; cy < rows; cy++) {
            for (int cx = 0; cx < cols; cx++) {
                // Wall to the right between (cx, cy) and (cx+1, cy)
                if (cx + 1 < cols)
                    walls.add(new int[]{cx, cy, cx + 1, cy, 1 + cx * 2 + 1, 1 + cy * 2});
                // Wall below between (cx, cy) and (cx, cy+1)
                if (cy + 1 < rows)
                    walls.add(new int[]{cx, cy, cx, cy + 1, 1 + cx * 2, 1 + cy * 2 + 1});
            }
        }
        Collections.shuffle(walls, random);

        for (int[] wall : walls) {
            int a = wall[1] * cols + wall[0];
            int b = wall[3] * cols + wall[2];
            if (uf.union(a, b)) {
                // The two cells were in different regions: remove the wall between them
                maze.getCell(wall[4], wall[5]).setType(CellType.FLOOR);
            }
        }

        SpawnMaker.place(maze, playerCount);
        return maze;
    }

    /**
     * Ensures the value is odd, as required by the logical cell grid.
     * If the value is even, it is incremented by 1.
     *
     * @param n the dimension to adjust
     * @return the nearest odd value greater than or equal to {@code n}
     */
    private int toOdd(int n) { return n % 2 == 0 ? n + 1 : n; }
}