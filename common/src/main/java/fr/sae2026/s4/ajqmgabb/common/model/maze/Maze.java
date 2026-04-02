package fr.sae2026.s4.ajqmgabb.common.model.maze;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Represents the game maze as a 2D grid of {@link Cell} objects.
 * <p>
 * On construction, the grid is filled with walls. Border cells are always
 * indestructible {@link CellType#WALL}; interior cells have a 1-in-3 chance
 * of being {@link CellType#DESTRUCTIBLE_WALL}, and the rest are plain walls.
 * Maze generation algorithms then carve floor cells into this initial grid.
 * </p>
 */
public class Maze {

    /** Width of the maze in cells. */
    private final int width;

    /** Height of the maze in cells. */
    private final int height;

    /** The 2D grid of cells, indexed as {@code cells[x][y]}. */
    private final Cell[][] cells;

    /**
     * Constructs a maze of the given dimensions.
     * <p>
     * Border cells are always set to {@link CellType#WALL}.
     * Interior cells have approximately a 1-in-3 chance of being
     * {@link CellType#DESTRUCTIBLE_WALL}; the remainder are {@link CellType#WALL}.
     * </p>
     *
     * @param width  the maze width in cells
     * @param height the maze height in cells
     */
    public Maze(int width, int height) {
        this.width = width;
        this.height = height;
        this.cells = new Cell[width][height];
        Random r = new Random();
        for (int x = 0; x < width; x++)
            for (int y = 0; y < height; y++) {
                if (!isBorder(x, y)) {
                    // ~1/3 probability of a destructible wall for interior cells
                    if ((r.nextInt() % 3) == 0) {
                        cells[x][y] = new Cell(x, y, CellType.DESTRUCTIBLE_WALL);
                    } else {
                        cells[x][y] = new Cell(x, y, CellType.WALL);
                    }
                } else {
                    cells[x][y] = new Cell(x, y, CellType.WALL);
                }
            }
    }

    /**
     * Returns whether the given coordinates correspond to a border cell
     * (first or last row/column).
     *
     * @param x the X coordinate
     * @param y the Y coordinate
     * @return {@code true} if the cell is on the maze border
     */
    private boolean isBorder(int x, int y) {
        return (x == 0 || y == 0 || x == width - 1 || y == height - 1);
    }

    /**
     * @return the width of the maze in cells
     */
    public int getWidth() { return width; }

    /**
     * @return the height of the maze in cells
     */
    public int getHeight() { return height; }

    /**
     * Returns the cell at the given coordinates.
     *
     * @param x the X coordinate
     * @param y the Y coordinate
     * @return the {@link Cell} at {@code (x, y)}
     * @throws IllegalArgumentException if the coordinates are out of bounds
     */
    public Cell getCell(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height)
            throw new IllegalArgumentException("Out-of-bounds coordinates: " + x + "," + y);
        return cells[x][y];
    }

    /**
     * Returns whether the cell at {@code (x, y)} is an indestructible wall.
     *
     * @param x the X coordinate
     * @param y the Y coordinate
     * @return {@code true} if the cell type is {@link CellType#WALL}
     */
    public boolean isWall(int x, int y) {
        return getCell(x, y).getType() == CellType.WALL;
    }

    /**
     * Returns whether the given coordinates are within the maze boundaries.
     *
     * @param x the X coordinate
     * @param y the Y coordinate
     * @return {@code true} if {@code (x, y)} is a valid cell position
     */
    public boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    /**
     * Returns all cells of type {@link CellType#SPAWN}.
     *
     * @return a list of spawn point cells in row-major order
     */
    public List<Cell> getSpawnPoints() {
        List<Cell> spawns = new ArrayList<>();
        for (int x = 0; x < width; x++)
            for (int y = 0; y < height; y++)
                if (cells[x][y].getType() == CellType.SPAWN)
                    spawns.add(cells[x][y]);
        return spawns;
    }

    /**
     * Returns a console-friendly string representation of the maze for debugging.
     * Each cell type is rendered as a distinct character:
     * {@code █} for walls, {@code ' '} for floor, {@code ░} for destructible walls, {@code S} for spawns.
     *
     * @return a multi-line string visualising the maze layout
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                switch (cells[x][y].getType()) {
                    case WALL              -> sb.append("█");
                    case FLOOR             -> sb.append(" ");
                    case DESTRUCTIBLE_WALL -> sb.append("░");
                    case SPAWN             -> sb.append("S");
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}