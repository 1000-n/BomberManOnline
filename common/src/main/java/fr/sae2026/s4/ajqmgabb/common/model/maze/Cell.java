package fr.sae2026.s4.ajqmgabb.common.model.maze;

/**
 * Represents a single cell in the maze grid.
 * <p>
 * Each cell has a fixed position and a mutable {@link CellType} that determines
 * its role in the maze (wall, floor, spawn point, etc.).
 * </p>
 */
public class Cell {

    /** X coordinate of this cell in the maze grid. */
    private final int x;

    /** Y coordinate of this cell in the maze grid. */
    private final int y;

    /** The current type of this cell, which may change during maze generation or gameplay. */
    private CellType type;

    /**
     * Constructs a new cell at the given position with the specified type.
     *
     * @param x    the X coordinate
     * @param y    the Y coordinate
     * @param type the initial cell type
     */
    public Cell(int x, int y, CellType type) {
        this.x = x;
        this.y = y;
        this.type = type;
    }

    /**
     * @return the X coordinate of this cell
     */
    public int getX() { return x; }

    /**
     * @return the Y coordinate of this cell
     */
    public int getY() { return y; }

    /**
     * @return the current type of this cell
     */
    public CellType getType() { return type; }

    /**
     * Updates the type of this cell.
     * Used during maze generation (carving passages, placing spawns)
     * and during gameplay (destroying destructible walls).
     *
     * @param type the new cell type
     */
    public void setType(CellType type) { this.type = type; }

    /**
     * Returns whether this cell can be traversed by a player or bomb.
     * Only {@link CellType#FLOOR} and {@link CellType#SPAWN} cells are passable.
     *
     * @return {@code true} if the cell can be entered
     */
    public boolean isPassable() {
        return type == CellType.FLOOR || type == CellType.SPAWN;
    }

    /**
     * Returns a string representation of this cell for debugging purposes.
     *
     * @return a string in the format {@code Cell(x,y,type)}
     */
    @Override
    public String toString() {
        return "Cell(" + x + "," + y + "," + type + ")";
    }
}