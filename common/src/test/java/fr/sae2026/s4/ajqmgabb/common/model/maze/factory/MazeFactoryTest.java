package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MazeFactoryTest {

    @Test
    void createMazeWithDfs() {
        Maze maze = MazeFactory.createMaze(11, 11, 2, GenerationAlgorithm.DFS);
        assertNotNull(maze);
        assertEquals(11, maze.getWidth());
        assertEquals(11, maze.getHeight());
    }

    @Test
    void createMazeWithRandomMerge() {
        Maze maze = MazeFactory.createMaze(11, 11, 2, GenerationAlgorithm.RANDOM_MERGE);
        assertNotNull(maze);
        assertEquals(11, maze.getWidth());
        assertEquals(11, maze.getHeight());
    }

    @Test
    void createMazeWithPrim() {
        Maze maze = MazeFactory.createMaze(11, 11, 2, GenerationAlgorithm.PRIM);
        assertNotNull(maze);
        assertEquals(11, maze.getWidth());
        assertEquals(11, maze.getHeight());
    }

    @Test
    void createMazeWithRecursiveDivision() {
        Maze maze = MazeFactory.createMaze(11, 11, 2, GenerationAlgorithm.RECURSIVE_DIVISION);
        assertNotNull(maze);
        assertEquals(11, maze.getWidth());
        assertEquals(11, maze.getHeight());
    }

    @Test
    void allAlgorithmsProduceValidMaze() {
        for (GenerationAlgorithm algo : GenerationAlgorithm.values()) {
            Maze maze = MazeFactory.createMaze(9, 9, 2, algo);
            assertNotNull(maze, "Algo " + algo + " doit produire un labyrinthe non-null");
            assertEquals(9, maze.getWidth());
            assertEquals(9, maze.getHeight());
        }
    }
}
