package fr.sae2026.s4.ajqmgabb.common.model.entity;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExplosionTest {

    // -----------------------------------------------------------------------
    // isActive
    // -----------------------------------------------------------------------

    @Test
    void isActiveReturnsTrueWithinDuration() {
        Explosion exp = new Explosion(List.of(), 1000L, 500L);
        assertTrue(exp.isActive(1200L), "nowMs=1200 < createdAt+duration=1500 → actif");
    }

    @Test
    void isActiveReturnsFalseAtExactExpiry() {
        Explosion exp = new Explosion(List.of(), 1000L, 500L);
        // nowMs - createdAt = 500 = durationMs → NOT active (strict <)
        assertFalse(exp.isActive(1500L), "nowMs=1500, diff=500 = durationMs → inactif");
    }

    @Test
    void isActiveReturnsFalseAfterExpiry() {
        Explosion exp = new Explosion(List.of(), 1000L, 500L);
        assertFalse(exp.isActive(2000L));
    }

    @Test
    void isActiveJustBeforeExpiry() {
        Explosion exp = new Explosion(List.of(), 0L, Explosion.DEFAULT_DURATION_MS);
        assertTrue(exp.isActive(Explosion.DEFAULT_DURATION_MS - 1));
    }

    // -----------------------------------------------------------------------
    // containsCell
    // -----------------------------------------------------------------------

    @Test
    void containsCellReturnsTrueWhenCellPresent() {
        List<int[]> cells = Arrays.asList(new int[]{2, 3}, new int[]{5, 7});
        Explosion exp = new Explosion(cells, 0L, 1000L);
        assertTrue(exp.containsCell(2, 3));
        assertTrue(exp.containsCell(5, 7));
    }

    @Test
    void containsCellReturnsFalseWhenAbsent() {
        List<int[]> cells = Arrays.asList(new int[]{2, 3});
        Explosion exp = new Explosion(cells, 0L, 1000L);
        assertFalse(exp.containsCell(9, 9));
    }

    @Test
    void containsCellReturnsFalseOnWrongCoordinate() {
        // x matches but y doesn't
        List<int[]> cells = Arrays.asList(new int[]{3, 5});
        Explosion exp = new Explosion(cells, 0L, 1000L);
        assertFalse(exp.containsCell(3, 6));
        assertFalse(exp.containsCell(4, 5));
    }

    @Test
    void containsCellOnEmptyList() {
        Explosion exp = new Explosion(List.of(), 0L, 1000L);
        assertFalse(exp.containsCell(0, 0));
    }

    // -----------------------------------------------------------------------
    // getAffectedCells — liste immuable
    // -----------------------------------------------------------------------

    @Test
    void getAffectedCellsIsUnmodifiable() {
        List<int[]> cells = new java.util.ArrayList<>();
        cells.add(new int[]{1, 1});
        Explosion exp = new Explosion(cells, 0L, 1000L);
        List<int[]> result = exp.getAffectedCells();
        assertThrows(UnsupportedOperationException.class,
                () -> result.add(new int[]{9, 9}));
    }

    // -----------------------------------------------------------------------
    // DEFAULT_DURATION_MS
    // -----------------------------------------------------------------------

    @Test
    void defaultDurationMsIsOneSecond() {
        assertEquals(1000L, Explosion.DEFAULT_DURATION_MS);
    }

    // -----------------------------------------------------------------------
    // Accesseurs
    // -----------------------------------------------------------------------

    @Test
    void gettersReturnConstructorValues() {
        List<int[]> cells = List.of(new int[]{0, 0});
        Explosion exp = new Explosion(cells, 500L, 750L);
        assertEquals(500L, exp.getCreatedAt());
        assertEquals(750L, exp.getDurationMs());
    }
}
