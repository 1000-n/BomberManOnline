package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Couvre les branches non testées des générateurs de labyrinthes :
 * - Constructeurs avec graine (seed)
 * - toOdd() avec dimension paire → dimension impaire
 */
class MazeGeneratorExtendedTest {

    // -----------------------------------------------------------------------
    // MazeFactory — constructeur implicite
    // -----------------------------------------------------------------------

    @Test
    void mazeFactoryInstantiableCoversImplicitConstructor() {
        assertDoesNotThrow(() -> new MazeFactory());
    }

    // -----------------------------------------------------------------------
    // PrimMazeGenerator — constructeur avec graine
    // -----------------------------------------------------------------------

    @Test
    void primSeedConstructorProducesValidMaze() {
        Maze maze = new PrimMazeGenerator(42L).create(9, 9, 2);
        assertNotNull(maze);
        assertEquals(2, maze.getSpawnPoints().size());
    }

    @Test
    void primEvenDimensionsAreConvertedToOdd() {
        // toOdd(10) → 11 : dimension paire couvre la branche n%2==0
        Maze maze = new PrimMazeGenerator(42L).create(10, 10, 2);
        assertNotNull(maze);
        assertEquals(11, maze.getWidth());
        assertEquals(11, maze.getHeight());
    }

    // -----------------------------------------------------------------------
    // RandomMergeMazeGenerator — constructeur avec graine
    // -----------------------------------------------------------------------

    @Test
    void randomMergeSeedConstructorProducesValidMaze() {
        Maze maze = new RandomMergeMazeGenerator(42L).create(9, 9, 2);
        assertNotNull(maze);
        assertEquals(2, maze.getSpawnPoints().size());
    }

    @Test
    void randomMergeEvenDimensionsAreConvertedToOdd() {
        Maze maze = new RandomMergeMazeGenerator(42L).create(10, 10, 2);
        assertNotNull(maze);
        assertEquals(11, maze.getWidth());
        assertEquals(11, maze.getHeight());
    }

    // -----------------------------------------------------------------------
    // RecursiveDivisionMazeGenerator — constructeur avec graine
    // -----------------------------------------------------------------------

    @Test
    void recursiveDivisionSeedConstructorProducesValidMaze() {
        Maze maze = new RecursiveDivisionMazeGenerator(42L).create(9, 9, 2);
        assertNotNull(maze);
        assertEquals(2, maze.getSpawnPoints().size());
    }

    @Test
    void recursiveDivisionEvenDimensionsAreConvertedToOdd() {
        Maze maze = new RecursiveDivisionMazeGenerator(42L).create(10, 10, 2);
        assertNotNull(maze);
        assertEquals(11, maze.getWidth());
        assertEquals(11, maze.getHeight());
    }
}
