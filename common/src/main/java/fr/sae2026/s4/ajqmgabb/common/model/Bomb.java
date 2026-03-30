package fr.sae2026.s4.ajqmgabb.common.model;

import java.io.Serializable;

/**
 * Représente une bombe posée sur le terrain (Model — MVC).
 */
public class Bomb implements Serializable {

    private final int id;
    private final int ownerId;
    private final int x;
    private final int y;
    private final long placedAt;         // timestamp de pose (System.currentTimeMillis)
    private final long fuseTimeMs;       // délai avant explosion (ms)
    private final int explosionRadius;

    public Bomb(int id, int ownerId, int x, int y, long fuseTimeMs, int explosionRadius) {
        this.id = id;
        this.ownerId = ownerId;
        this.x = x;
        this.y = y;
        this.placedAt = System.currentTimeMillis();
        this.fuseTimeMs = fuseTimeMs;
        this.explosionRadius = explosionRadius;
    }

    public boolean shouldExplode() {
        return System.currentTimeMillis() - placedAt >= fuseTimeMs;
    }

    public long getRemainingMs() {
        return Math.max(0, fuseTimeMs - (System.currentTimeMillis() - placedAt));
    }

    // Getters
    public int getId() { return id; }
    public int getOwnerId() { return ownerId; }
    public int getX() { return x; }
    public int getY() { return y; }
    public long getFuseTimeMs() { return fuseTimeMs; }
    public int getExplosionRadius() { return explosionRadius; }
}
