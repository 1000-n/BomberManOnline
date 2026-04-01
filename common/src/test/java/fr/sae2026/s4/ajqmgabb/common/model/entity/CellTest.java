package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CellTest {

    @Test
    void constructorStoresCoordinatesAndType() {
        Cell c = new Cell(3, 7, CellType.FLOOR);
        assertEquals(3,           c.getX());
        assertEquals(7,           c.getY());
        assertEquals(CellType.FLOOR, c.getType());
    }

    // -----------------------------------------------------------------------
    // isPassable
    // -----------------------------------------------------------------------

    @Test
    void floorIsPassable() {
        assertTrue(new Cell(0, 0, CellType.FLOOR).isPassable());
    }

    @Test
    void spawnIsPassable() {
        assertTrue(new Cell(0, 0, CellType.SPAWN).isPassable());
    }

    @Test
    void wallIsNotPassable() {
        assertFalse(new Cell(0, 0, CellType.WALL).isPassable());
    }

    @Test
    void destructibleWallIsNotPassable() {
        assertFalse(new Cell(0, 0, CellType.DESTRUCTIBLE_WALL).isPassable());
    }

    // -----------------------------------------------------------------------
    // setType
    // -----------------------------------------------------------------------

    @Test
    void setTypeWallToFloor() {
        Cell c = new Cell(0, 0, CellType.WALL);
        c.setType(CellType.FLOOR);
        assertEquals(CellType.FLOOR, c.getType());
        assertTrue(c.isPassable());
    }

    @Test
    void setTypeDestructibleToFloor() {
        Cell c = new Cell(1, 1, CellType.DESTRUCTIBLE_WALL);
        c.setType(CellType.FLOOR);
        assertTrue(c.isPassable());
    }

    @Test
    void setTypeFloorToWall() {
        Cell c = new Cell(0, 0, CellType.FLOOR);
        c.setType(CellType.WALL);
        assertFalse(c.isPassable());
    }

    @Test
    void setTypeFloorToSpawn() {
        Cell c = new Cell(0, 0, CellType.FLOOR);
        c.setType(CellType.SPAWN);
        assertEquals(CellType.SPAWN, c.getType());
        assertTrue(c.isPassable());
    }

    // -----------------------------------------------------------------------
    // toString
    // -----------------------------------------------------------------------

    @Test
    void toStringContainsCoordinatesAndType() {
        Cell c = new Cell(2, 4, CellType.SPAWN);
        String s = c.toString();
        assertTrue(s.contains("2"),     "toString doit contenir x=2");
        assertTrue(s.contains("4"),     "toString doit contenir y=4");
        assertTrue(s.contains("SPAWN"), "toString doit contenir le type");
    }
}
