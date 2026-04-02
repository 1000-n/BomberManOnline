package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Explosion;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires d'ExplosionView (décorateur d'Explosion).
 * Aucune dépendance JavaFX.
 */
class ExplosionViewTest {

    private static Explosion baseExplosion(long createdAt, long durationMs) {
        return new Explosion(List.of(new int[]{1, 1}, new int[]{2, 1}), createdAt, durationMs);
    }

    // -----------------------------------------------------------------------
    // Constructeur
    // -----------------------------------------------------------------------

    @Test
    void constructorStoresVariantMod8() {
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 1000L), 11); // 11 % 8 = 3
        assertEquals(3, ev.getVariant());
    }

    @Test
    void constructorVariantZero() {
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 1000L), 0);
        assertEquals(0, ev.getVariant());
    }

    @Test
    void constructorVariantSeven() {
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 1000L), 7);
        assertEquals(7, ev.getVariant());
    }

    @Test
    void constructorPreservesAffectedCells() {
        Explosion base = baseExplosion(0L, 1000L);
        ExplosionView ev = new ExplosionView(base, 2);
        assertEquals(2, ev.getAffectedCells().size());
    }

    @Test
    void constructorPreservesCreatedAt() {
        ExplosionView ev = new ExplosionView(baseExplosion(500L, 1000L), 1);
        assertEquals(500L, ev.getCreatedAt());
    }

    @Test
    void constructorPreservesDurationMs() {
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 800L), 1);
        assertEquals(800L, ev.getDurationMs());
    }

    // -----------------------------------------------------------------------
    // getCurrentFrame — TOTAL_FRAMES = 14
    // -----------------------------------------------------------------------

    @Test
    void getCurrentFrameZeroAtStart() {
        // createdAt=0, duration=1000
        // elapsed = min(0-0, 999) = 0 → ratio=0 → frame=0
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 1000L), 0);
        assertEquals(0, ev.getCurrentFrame(0L));
    }

    @Test
    void getCurrentFrameMaxJustBeforeEnd() {
        // elapsed = min(999, 999) = 999 → ratio ≈ 0.999 → frame = 13
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 1000L), 0);
        assertEquals(13, ev.getCurrentFrame(999L));
    }

    @Test
    void getCurrentFrameMidpoint() {
        // elapsed = 500, ratio = 0.5 → frame = 7
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 1000L), 0);
        assertEquals(7, ev.getCurrentFrame(500L));
    }

    @Test
    void getCurrentFrameWithNonZeroCreatedAt() {
        // createdAt=200, duration=1000, nowMs=700 → elapsed=500 → frame=7
        ExplosionView ev = new ExplosionView(baseExplosion(200L, 1000L), 3);
        assertEquals(7, ev.getCurrentFrame(700L));
    }

    @Test
    void getCurrentFrameDoesNotExceedMax() {
        // nowMs far in the future → elapsed clamped to durationMs - 1 = 999
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 1000L), 0);
        assertEquals(13, ev.getCurrentFrame(100_000L));
    }

    // -----------------------------------------------------------------------
    // isActive — hérité d'Explosion
    // -----------------------------------------------------------------------

    @Test
    void isActiveReturnsTrueBeforeDurationEnds() {
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 1000L), 0);
        assertTrue(ev.isActive(999L));
    }

    @Test
    void isActiveReturnsFalseAfterDurationEnds() {
        ExplosionView ev = new ExplosionView(baseExplosion(0L, 1000L), 0);
        assertFalse(ev.isActive(1001L));
    }
}
