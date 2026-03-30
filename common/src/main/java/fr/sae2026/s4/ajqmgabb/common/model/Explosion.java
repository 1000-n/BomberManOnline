package fr.sae2026.s4.ajqmgabb.common.model;

import java.io.Serializable;
import java.util.List;

/**
 * Représente une explosion sur le terrain (Model — MVC).
 * Contient la liste des cases affectées.
 */
public class Explosion implements Serializable {

    private final int id;
    private final int originX;
    private final int originY;
    private final List<int[]> affectedCells;  // chaque int[] = {col, row}
    private final long startTime;
    private final long durationMs;

    public Explosion(int id, int originX, int originY, List<int[]> affectedCells, long durationMs) {
        this.id = id;
        this.originX = originX;
        this.originY = originY;
        this.affectedCells = affectedCells;
        this.startTime = System.currentTimeMillis();
        this.durationMs = durationMs;
    }

    public boolean isFinished() {
        return System.currentTimeMillis() - startTime >= durationMs;
    }

    public boolean affects(int col, int row) {
        for (int[] cell : affectedCells) {
            if (cell[0] == col && cell[1] == row) return true;
        }
        return false;
    }

    // Getters
    public int getId() { return id; }
    public int getOriginX() { return originX; }
    public int getOriginY() { return originY; }
    public List<int[]> getAffectedCells() { return affectedCells; }
    public long getDurationMs() { return durationMs; }
}
