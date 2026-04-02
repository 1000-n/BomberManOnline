package fr.sae2026.s4.ajqmgabb.common.model.entity;

/**
 * Represents the four cardinal movement directions, each associated with
 * a unit displacement vector {@code (dx, dy)}.
 */
public enum Direction {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    /** Horizontal displacement: {@code -1} (left), {@code 0} (none), or {@code 1} (right). */
    public final int dx;

    /** Vertical displacement: {@code -1} (up), {@code 0} (none), or {@code 1} (down). */
    public final int dy;

    /**
     * Constructs a direction with the given displacement vector.
     *
     * @param dx horizontal displacement
     * @param dy vertical displacement
     */
    Direction(int dx, int dy) { this.dx = dx; this.dy = dy; }
}