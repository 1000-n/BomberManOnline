package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Generates a perfect maze using the randomised Prim's algorithm.
 * <p>
 * Algorithm overview:
 * <ul>
 *   <li>The grid is initially filled with walls.</li>
 *   <li>A random odd-coordinate cell is carved as the starting point.</li>
 *   <li>Its neighbours (at distance 2) are added to a "frontier" list.</li>
 *   <li>At each step, a random frontier cell is picked:
 *       if at least one of its distance-2 neighbours is already carved,
 *       the intermediate wall is removed, the frontier cell is carved,
 *       and its own unvisited neighbours are added to the frontier.</li>
 * </ul>
 * </p>
 * <p>
 * Produces heavily branched mazes with many short dead ends radiating outward —
 * a very different texture from DFS and Kruskal.
 * </p>
 */
public class PrimMazeGenerator implements MazeGenerator {

    /**
     * The four cardinal directions expressed as steps of 2 cells,
     * used to jump between logical cells (skipping the wall in between).
     */
    private static final int[][] DIRS = {{0, -2}, {0, 2}, {-2, 0}, {2, 0}};

    /** Random number generator used for all stochastic choices. */
    private final Random random;

    /**
     * Constructs a generator with a random seed.
     */
    public PrimMazeGenerator()          { this.random = new Random(); }



    /**
     * Generates a perfect maze using randomised Prim's algorithm.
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

        boolean[][] inMaze   = new boolean[w][h]; // tracks which logical cells have been carved
        List<int[]> frontier = new ArrayList<>();  // candidate cells at distance 2 from a carved cell

        // Pick a random odd-coordinate starting cell
        int startX = 1 + 2 * random.nextInt((w - 1) / 2);
        int startY = 1 + 2 * random.nextInt((h - 1) / 2);
        carve(maze, inMaze, frontier, startX, startY);

        while (!frontier.isEmpty()) {
            // Pick a random frontier cell
            int   idx  = random.nextInt(frontier.size());
            int[] cell = frontier.get(idx);
            frontier.remove(idx);

            int cx = cell[0], cy = cell[1];
            if (inMaze[cx][cy]) continue; // already integrated by another path — skip

            // Find a already-carved neighbour at distance 2 to connect to
            List<int[]> neighbors = mazeNeighbors(maze, inMaze, cx, cy);
            if (!neighbors.isEmpty()) {
                int[] chosen = neighbors.get(random.nextInt(neighbors.size()));
                // Carve the intermediate wall between the frontier cell and the chosen neighbour
                int wallX = (cx + chosen[0]) / 2;
                int wallY = (cy + chosen[1]) / 2;
                maze.getCell(wallX, wallY).setType(CellType.FLOOR);
                carve(maze, inMaze, frontier, cx, cy);
            }
        }

        SpawnMaker.place(maze, playerCount);
        return maze;
    }

    /**
     * Marks the cell at {@code (x, y)} as carved and adds its unvisited
     * distance-2 neighbours to the frontier list.
     *
     * @param maze     the maze being generated
     * @param inMaze   tracks which cells have already been carved
     * @param frontier the list of candidate frontier cells
     * @param x        the X coordinate of the cell to carve
     * @param y        the Y coordinate of the cell to carve
     */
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

    /**
     * Returns the distance-2 neighbours of {@code (x, y)} that have already been carved.
     * Used to find a connection point when integrating a frontier cell into the maze.
     *
     * @param maze   the maze being generated
     * @param inMaze tracks which cells have already been carved
     * @param x      the X coordinate of the frontier cell
     * @param y      the Y coordinate of the frontier cell
     * @return a list of already-carved neighbours at distance 2
     */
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

    /**
     * Ensures the value is odd, as required by the logical cell grid.
     * If the value is even, it is incremented by 1.
     *
     * @param n the dimension to adjust
     * @return the nearest odd value greater than or equal to {@code n}
     */
    private int toOdd(int n) { return n % 2 == 0 ? n + 1 : n; }
}