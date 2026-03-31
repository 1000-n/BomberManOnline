package fr.sae2026.s4.ajqmgabb.common.model.entity;

import java.util.Collections;
import java.util.List;

public class Explosion {

    public static final long DEFAULT_DURATION_MS = 1000L;

    private final List<int[]> affectedCells;
    private final long createdAt;
    private final long durationMs;

    public Explosion(List<int[]> affectedCells, long createdAt, long durationMs) {
        this.affectedCells = affectedCells;
        this.createdAt = createdAt;
        this.durationMs = durationMs;
    }

    public boolean isActive(long nowMs) {
        return nowMs - createdAt < durationMs;
    }

    public boolean containsCell(int x, int y) {
        for (int[] cell : affectedCells) {
            if (cell[0] == x && cell[1] == y) return true;
        }
        return false;
    }

    public List<int[]> getAffectedCells() { return Collections.unmodifiableList(affectedCells); }
    public long getCreatedAt()  { return createdAt; }
    public long getDurationMs() { return durationMs; }
}
