package fr.sae2026.s4.ajqmgabb.common.model;

import java.io.Serializable;

/**
 * Représente une case du labyrinthe (Model — MVC).
 */
public class Cell implements Serializable {

    private final int x;
    private final int y;
    private CellType type;

    public Cell(int x, int y, CellType type) {
        this.x = x;
        this.y = y;
        this.type = type;
    }

    public boolean isWalkable() {
        return type == CellType.FLOOR || type == CellType.SPAWN;
    }

    // Getters / Setters
    public int getX() { return x; }
    public int getY() { return y; }
    public CellType getType() { return type; }
    public void setType(CellType type) { this.type = type; }
}
