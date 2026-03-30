package fr.sae2026.s4.ajqmgabb.common.model.entity;

public enum Direction {
    UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);
    public final int dx;
    public final int dy;
    Direction(int dx, int dy) { this.dx = dx; this.dy = dy; }
}
