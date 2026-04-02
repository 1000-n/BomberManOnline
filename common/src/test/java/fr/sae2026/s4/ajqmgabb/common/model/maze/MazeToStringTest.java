package fr.sae2026.s4.ajqmgabb.common.model.maze;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MazeToStringTest {

    @Test
    void toStringContainsWallChar() {
        Maze maze = new Maze(5, 5);
        maze.getCell(2, 2).setType(CellType.WALL);
        assertTrue(maze.toString().contains("█"));
    }

    @Test
    void toStringContainsFloorChar() {
        Maze maze = new Maze(5, 5);
        maze.getCell(2, 2).setType(CellType.FLOOR);
        assertTrue(maze.toString().contains(" "));
    }

    @Test
    void toStringContainsSpawnChar() {
        Maze maze = new Maze(5, 5);
        maze.getCell(2, 2).setType(CellType.SPAWN);
        assertTrue(maze.toString().contains("S"));
    }

    @Test
    void toStringContainsDestructibleWallChar() {
        Maze maze = new Maze(5, 5);
        maze.getCell(2, 2).setType(CellType.DESTRUCTIBLE_WALL);
        assertTrue(maze.toString().contains("░"));
    }

    @Test
    void toStringContainsAllFourCellTypes() {
        Maze maze = new Maze(5, 5);
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        maze.getCell(1, 1).setType(CellType.FLOOR);
        maze.getCell(2, 2).setType(CellType.SPAWN);
        maze.getCell(3, 3).setType(CellType.DESTRUCTIBLE_WALL);
        String s = maze.toString();
        assertTrue(s.contains("█"), "WALL → █");
        assertTrue(s.contains(" "), "FLOOR → espace");
        assertTrue(s.contains("S"), "SPAWN → S");
        assertTrue(s.contains("░"), "DESTRUCTIBLE_WALL → ░");
    }

    @Test
    void toStringHasHeightLines() {
        int h = 4;
        Maze maze = new Maze(3, h);
        String s = maze.toString();
        // toString() ajoute '\n' après chaque ligne, donc split donne h lignes non-vides
        long lines = s.chars().filter(c -> c == '\n').count();
        assertEquals(h, lines);
    }
}
