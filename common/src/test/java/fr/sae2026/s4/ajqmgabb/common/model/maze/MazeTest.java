package fr.sae2026.s4.ajqmgabb.common.model.maze;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MazeTest {

    @Test
    void dimensionsAreCorrect() {
        Maze maze = new Maze(11, 9);
        assertEquals(11, maze.getWidth());
        assertEquals(9, maze.getHeight());
    }

    // -----------------------------------------------------------------------
    // inBounds
    // -----------------------------------------------------------------------

    @Test
    void inBoundsReturnsTrueForCornerCells() {
        Maze maze = new Maze(7, 7);
        assertTrue(maze.inBounds(0, 0));
        assertTrue(maze.inBounds(6, 6));
        assertTrue(maze.inBounds(6, 0));
        assertTrue(maze.inBounds(0, 6));
    }

    @Test
    void inBoundsReturnsFalseForNegativeCoords() {
        Maze maze = new Maze(5, 5);
        assertFalse(maze.inBounds(-1, 0));
        assertFalse(maze.inBounds(0, -1));
        assertFalse(maze.inBounds(-1, -1));
    }

    @Test
    void inBoundsReturnsFalseForTooLargeCoords() {
        Maze maze = new Maze(5, 5);
        assertFalse(maze.inBounds(5, 0));
        assertFalse(maze.inBounds(0, 5));
        assertFalse(maze.inBounds(5, 5));
    }

    // -----------------------------------------------------------------------
    // getCell
    // -----------------------------------------------------------------------

    @Test
    void getCellReturnsNonNull() {
        Maze maze = new Maze(5, 5);
        assertNotNull(maze.getCell(2, 2));
    }

    @Test
    void getCellThrowsForOutOfBoundsX() {
        Maze maze = new Maze(5, 5);
        assertThrows(IllegalArgumentException.class, () -> maze.getCell(5, 0));
    }

    @Test
    void getCellThrowsForNegativeCoords() {
        Maze maze = new Maze(5, 5);
        assertThrows(IllegalArgumentException.class, () -> maze.getCell(-1, 2));
    }

    @Test
    void getCellCoordinatesMatchIndices() {
        Maze maze = new Maze(7, 7);
        for (int x = 0; x < 7; x++)
            for (int y = 0; y < 7; y++) {
                Cell c = maze.getCell(x, y);
                assertEquals(x, c.getX());
                assertEquals(y, c.getY());
            }
    }

    // -----------------------------------------------------------------------
    // setType / isWall / isPassable
    // -----------------------------------------------------------------------

    @Test
    void setCellTypeToFloor_isPassable() {
        Maze maze = new Maze(5, 5);
        maze.getCell(2, 2).setType(CellType.FLOOR);
        assertTrue(maze.getCell(2, 2).isPassable());
        assertFalse(maze.isWall(2, 2));
    }

    @Test
    void setCellTypeToWall_isNotPassable() {
        Maze maze = new Maze(5, 5);
        maze.getCell(2, 2).setType(CellType.WALL);
        assertFalse(maze.getCell(2, 2).isPassable());
        assertTrue(maze.isWall(2, 2));
    }

    @Test
    void spawnCellIsPassable() {
        Maze maze = new Maze(5, 5);
        maze.getCell(1, 1).setType(CellType.SPAWN);
        assertTrue(maze.getCell(1, 1).isPassable());
    }

    // -----------------------------------------------------------------------
    // Spawn points
    // -----------------------------------------------------------------------

    @Test
    void getSpawnPointsReturnsEmptyIfNoneSet() {
        Maze maze = new Maze(5, 5);
        // La Maze() par défaut ne crée pas de spawns — seulement WALL/DESTRUCTIBLE_WALL
        assertTrue(maze.getSpawnPoints().isEmpty());
    }

    @Test
    void getSpawnPointsReturnsAllSpawns() {
        Maze maze = new Maze(7, 7);
        maze.getCell(1, 1).setType(CellType.SPAWN);
        maze.getCell(5, 5).setType(CellType.SPAWN);
        List<Cell> spawns = maze.getSpawnPoints();
        assertEquals(2, spawns.size());
    }

    @Test
    void getSpawnPointsReturnsOnlySpawnCells() {
        Maze maze = new Maze(7, 7);
        maze.getCell(1, 1).setType(CellType.SPAWN);
        maze.getCell(2, 2).setType(CellType.FLOOR);
        List<Cell> spawns = maze.getSpawnPoints();
        assertEquals(1, spawns.size());
        assertEquals(CellType.SPAWN, spawns.get(0).getType());
    }
}
