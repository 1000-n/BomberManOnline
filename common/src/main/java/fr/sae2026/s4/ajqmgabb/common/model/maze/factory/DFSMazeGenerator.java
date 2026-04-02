package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Generates a perfect maze using exhaustive DFS (recursive backtracker algorithm).
 * <p>
 * Algorithm overview:
 * <ul>
 *   <li>The grid is initially filled with walls.</li>
 *   <li>Traversal starts from an odd-coordinate cell (logical cells sit at odd coordinates).</li>
 *   <li>The algorithm recursively carves passages by picking an unvisited neighbour at random
 *       and removing the wall between them.</li>
 *   <li>Produces mazes with long, winding corridors and a low branching factor.</li>
 * </ul>
 * </p>
 */
public class DFSMazeGenerator implements MazeGenerator {

    /**
     * The four cardinal directions expressed as steps of 2 cells,
     * used to jump from one logical cell to the next (skipping the wall in between).
     */
    private static final int[][] DIRS = {{0, -2}, {0, 2}, {-2, 0}, {2, 0}};

    /** Random number generator used to shuffle directions at each DFS step. */
    private final Random random;

    /**
     * Constructs a generator with a random seed.
     */
    public DFSMazeGenerator() { this.random = new Random(); }

    /**
     * Constructs a generator with a fixed seed for reproducible mazes.
     *
     * @param seed the seed for the random number generator
     */
    public DFSMazeGenerator(long seed) { this.random = new Random(seed); }

    /**
     * Generates a perfect maze of the requested size and places player spawn points.
     * <p>
     * Width and height are adjusted to the nearest odd value to ensure the
     * logical cell grid aligns correctly with the wall grid.
     * </p>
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

        boolean[][] visited = new boolean[w][h];
        dfs(maze, visited, 1, 1);
        SpawnMaker.place(maze, playerCount);
        return maze;
    }

    /**
     * Recursively carves passages from cell {@code (x, y)} using depth-first search.
     * <p>
     * At each step, the current cell is marked as visited and set to {@link CellType#FLOOR}.
     * Neighbours are explored in a random order; when an unvisited neighbour is found,
     * the intermediate wall cell is also carved before recursing into the neighbour.
     * </p>
     *
     * @param maze    the maze being generated
     * @param visited tracks which logical cells have already been carved
     * @param x       the X coordinate of the current cell
     * @param y       the Y coordinate of the current cell
     */
    private void dfs(Maze maze, boolean[][] visited, int x, int y) {
        visited[x][y] = true;
        maze.getCell(x, y).setType(CellType.FLOOR);

        List<int[]> dirs = shuffledDirs();
        for (int[] d : dirs) {
            int nx = x + d[0];
            int ny = y + d[1];
            if (maze.inBounds(nx, ny) && !visited[nx][ny]) {
                // Carve the intermediate wall cell between the current and neighbour cells
                maze.getCell(x + d[0] / 2, y + d[1] / 2).setType(CellType.FLOOR);
                dfs(maze, visited, nx, ny);
            }
        }
    }

    /**
     * Returns a shuffled copy of the direction array for randomised DFS traversal.
     *
     * @return a randomly ordered list of direction vectors
     */
    private List<int[]> shuffledDirs() {
        List<int[]> dirs = new ArrayList<>(List.of(DIRS));
        Collections.shuffle(dirs, random);
        return dirs;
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