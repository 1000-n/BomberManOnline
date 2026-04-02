package fr.sae2026.s4.ajqmgabb.common.model.entity;

import java.util.Collections;
import java.util.List;

/**
 * Represents an explosion produced by a detonated {@link Bomb}.
 * <p>
 * An explosion has a fixed duration and affects a set of cells determined
 * at the time of detonation. It is used both for damage resolution and
 * for driving the visual animation on the client side.
 * </p>
 */
public class Explosion {

    /** Default duration in milliseconds for which an explosion remains active. */
    public static final long DEFAULT_DURATION_MS = 1000L;

    /** The list of cells affected by this explosion, as {@code [x, y]} arrays. */
    private final List<int[]> affectedCells;

    /** Timestamp in milliseconds at which this explosion was created. */
    private final long createdAt;

    /** Duration in milliseconds for which this explosion remains active. */
    private final long durationMs;

    /**
     * Constructs a new explosion.
     *
     * @param affectedCells the list of cells hit by the blast
     * @param createdAt     the timestamp in milliseconds when the explosion occurred
     * @param durationMs    how long the explosion remains active, in milliseconds
     */
    public Explosion(List<int[]> affectedCells, long createdAt, long durationMs) {
        this.affectedCells = affectedCells;
        this.createdAt = createdAt;
        this.durationMs = durationMs;
    }

    /**
     * Returns whether this explosion is still active at the given timestamp.
     *
     * @param nowMs the current game time in milliseconds
     * @return {@code true} if the explosion has not yet expired
     */
    public boolean isActive(long nowMs) {
        return nowMs - createdAt < durationMs;
    }

    /**
     * Returns whether the given cell is within this explosion's blast zone.
     *
     * @param x the X coordinate to check
     * @param y the Y coordinate to check
     * @return {@code true} if the cell was affected by this explosion
     */
    public boolean containsCell(int x, int y) {
        for (int[] cell : affectedCells) {
            if (cell[0] == x && cell[1] == y) return true;
        }
        return false;
    }

    /**
     * @return an unmodifiable view of the cells affected by this explosion
     */
    public List<int[]> getAffectedCells() { return Collections.unmodifiableList(affectedCells); }

    /**
     * @return the timestamp in milliseconds at which this explosion was created
     */
    public long getCreatedAt()  { return createdAt; }

    /**
     * @return the duration in milliseconds for which this explosion remains active
     */
    public long getDurationMs() { return durationMs; }
}