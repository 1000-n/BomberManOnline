package fr.sae2026.s4.ajqmgabb.common.model.maze;

public class Cell {

    private final int x;
    private final int y;
    private CellType type;

    public Cell(int x, int y, CellType type) {
        this.x = x;
        this.y = y;
        this.type = type;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public CellType getType() { return type; }
    public void setType(CellType type) { this.type = type; }

    public boolean isPassable() {
        return type == CellType.FLOOR || type == CellType.SPAWN;
    }

    @Override
    public String toString() {
        return "Cell(" + x + "," + y + "," + type + ")";
    }
}