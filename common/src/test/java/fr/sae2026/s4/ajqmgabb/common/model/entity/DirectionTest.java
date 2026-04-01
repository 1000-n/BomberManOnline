package fr.sae2026.s4.ajqmgabb.common.model.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DirectionTest {

    @Test
    void upHasCorrectDeltas() {
        assertEquals(0,  Direction.UP.dx);
        assertEquals(-1, Direction.UP.dy);
    }

    @Test
    void downHasCorrectDeltas() {
        assertEquals(0, Direction.DOWN.dx);
        assertEquals(1, Direction.DOWN.dy);
    }

    @Test
    void leftHasCorrectDeltas() {
        assertEquals(-1, Direction.LEFT.dx);
        assertEquals(0,  Direction.LEFT.dy);
    }

    @Test
    void rightHasCorrectDeltas() {
        assertEquals(1, Direction.RIGHT.dx);
        assertEquals(0, Direction.RIGHT.dy);
    }

    @Test
    void allFourDirectionsExist() {
        assertEquals(4, Direction.values().length);
    }

    @Test
    void upAndDownAreOpposites() {
        assertEquals(Direction.UP.dx  + Direction.DOWN.dx,  0);
        assertEquals(Direction.UP.dy  + Direction.DOWN.dy,  0);
    }

    @Test
    void leftAndRightAreOpposites() {
        assertEquals(Direction.LEFT.dx + Direction.RIGHT.dx, 0);
        assertEquals(Direction.LEFT.dy + Direction.RIGHT.dy, 0);
    }

    @Test
    void eachDirectionMovesExactlyOneCell() {
        for (Direction d : Direction.values()) {
            int manhattan = Math.abs(d.dx) + Math.abs(d.dy);
            assertEquals(1, manhattan, d + " doit déplacer exactement 1 case");
        }
    }

    @Test
    void noTwoDirectionsHaveSameDeltas() {
        Direction[] all = Direction.values();
        for (int i = 0; i < all.length; i++)
            for (int j = i + 1; j < all.length; j++)
                assertFalse(all[i].dx == all[j].dx && all[i].dy == all[j].dy,
                        all[i] + " et " + all[j] + " ont les mêmes deltas");
    }
}
