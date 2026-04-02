package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.Random;

/**
 * Generates a perfect maze using the recursive division algorithm.
 * <p>
 * Algorithm overview:
 * <ul>
 *   <li>The grid starts fully open (all cells and corridors set to {@link CellType#FLOOR}).</li>
 *   <li>The space is recursively split into two sub-regions by a horizontal or vertical wall,
 *       with a single random passage left in each wall.</li>
 *   <li>Produces mazes with a distinct "rooms connected by corridors" structure,
 *       very different from DFS (winding) and Prim (star-shaped).</li>
 * </ul>
 * </p>
 * <p>
 * Coordinate conventions:
 * <ul>
 *   <li>Logical cells sit at odd positions: cell {@code (cx, cy)} → grid {@code (2cx+1, 2cy+1)}.</li>
 *   <li>Horizontal corridors (left-right) are at even x, odd y: {@code (2cx+2, 2cy+1)}.</li>
 *   <li>Vertical corridors (top-bottom) are at odd x, even y: {@code (2cx+1, 2cy+2)}.</li>
 *   <li>Pillars (even x, even y) always remain {@link CellType#WALL}.</li>
 * </ul>
 * </p>
 */
public class RecursiveDivisionMazeGenerator implements MazeGenerator {

    /** Random number generator used for wall placement and passage selection. */
    private final Random random;

    /**
     * Constructs a generator with a random seed.
     */
    public RecursiveDivisionMazeGenerator()          { this.random = new Random(); }


    /**
     * Generates a perfect maze using recursive division.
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
        Maze maze = new Maze(w, h); // all cells start as WALL

        int cellCols = (w - 1) / 2;
        int cellRows = (h - 1) / 2;

        // Open all logical cells (odd x, odd y)
        for (int cx = 0; cx < cellCols; cx++)
            for (int cy = 0; cy < cellRows; cy++)
                maze.getCell(toGrid(cx), toGrid(cy)).setType(CellType.FLOOR);

        // Open all horizontal corridors between adjacent cells (even x, odd y)
        for (int cx = 0; cx < cellCols - 1; cx++)
            for (int cy = 0; cy < cellRows; cy++)
                maze.getCell(toGrid(cx) + 1, toGrid(cy)).setType(CellType.FLOOR);

        // Open all vertical corridors between adjacent cells (odd x, even y)
        for (int cx = 0; cx < cellCols; cx++)
            for (int cy = 0; cy < cellRows - 1; cy++)
                maze.getCell(toGrid(cx), toGrid(cy) + 1).setType(CellType.FLOOR);

        // Pillars (even x, even y) are never touched and remain WALL

        divide(maze, 0, 0, cellCols - 1, cellRows - 1);

        SpawnMaker.place(maze, playerCount);
        return maze;
    }

    // -----------------------------------------------------------------------
    // Recursive division
    // -----------------------------------------------------------------------

    /**
     * Recursively divides the cell region {@code [cx1,cy1] → [cx2,cy2]} by placing walls.
     * <p>
     * {@code cx} and {@code cy} are zero-based cell indices, not grid coordinates.
     * At each step, the larger dimension is preferred to avoid very narrow bands.
     * A single corridor is kept open in each wall as the mandatory passage.
     * </p>
     *
     * @param maze the maze being generated
     * @param cx1  left boundary (inclusive) in cell coordinates
     * @param cy1  top boundary (inclusive) in cell coordinates
     * @param cx2  right boundary (inclusive) in cell coordinates
     * @param cy2  bottom boundary (inclusive) in cell coordinates
     */
    private void divide(Maze maze, int cx1, int cy1, int cx2, int cy2) {
        int cols = cx2 - cx1 + 1; // number of cell columns in this region
        int rows = cy2 - cy1 + 1; // number of cell rows in this region

        if (cols < 2 && rows < 2) return; // single cell — nothing to divide

        // Prefer splitting the larger dimension to avoid very thin strips
        boolean horizontal;
        if (cols < 2)      horizontal = true;
        else if (rows < 2) horizontal = false;
        else               horizontal = random.nextInt(rows + cols) < rows;

        if (horizontal) {
            // Place a horizontal wall between row wy and wy+1 (wy ∈ [cy1, cy2-1])
            int wy = cy1 + random.nextInt(rows - 1);
            // Leave one random column open as the passage (px ∈ [cx1, cx2])
            int px = cx1 + random.nextInt(cols);

            // Close all vertical corridors crossing the wall, except at the passage column
            for (int cx = cx1; cx <= cx2; cx++) {
                if (cx != px) {
                    // Corridor between cell (cx, wy) and (cx, wy+1) sits at grid (2cx+1, 2wy+2)
                    maze.getCell(toGrid(cx), toGrid(wy) + 1).setType(CellType.WALL);
                }
            }

            divide(maze, cx1, cy1,    cx2, wy);
            divide(maze, cx1, wy + 1, cx2, cy2);

        } else {
            // Place a vertical wall between column wx and wx+1 (wx ∈ [cx1, cx2-1])
            int wx = cx1 + random.nextInt(cols - 1);
            // Leave one random row open as the passage (py ∈ [cy1, cy2])
            int py = cy1 + random.nextInt(rows);

            // Close all horizontal corridors crossing the wall, except at the passage row
            for (int cy = cy1; cy <= cy2; cy++) {
                if (cy != py) {
                    // Corridor between cell (wx, cy) and (wx+1, cy) sits at grid (2wx+2, 2cy+1)
                    maze.getCell(toGrid(wx) + 1, toGrid(cy)).setType(CellType.WALL);
                }
            }

            divide(maze, cx1,    cy1, wx, cy2);
            divide(maze, wx + 1, cy1, cx2, cy2);
        }
    }

    // -----------------------------------------------------------------------
    // Utilities
    // -----------------------------------------------------------------------

    /**
     * Converts a zero-based cell index to its corresponding odd grid coordinate.
     *
     * @param i the cell index
     * @return the grid coordinate {@code 2i + 1}
     */
    private static int toGrid(int i) { return 2 * i + 1; }

    /**
     * Ensures the value is odd, as required by the logical cell grid.
     * If the value is even, it is incremented by 1.
     *
     * @param n the dimension to adjust
     * @return the nearest odd value greater than or equal to {@code n}
     */
    private static int toOdd(int n) { return n % 2 == 0 ? n + 1 : n; }
}