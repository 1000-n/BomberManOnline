package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

/**
 * Factory class for maze generation.
 * <p>
 * Implements the <b>Factory</b> design pattern: {@link #createMaze} selects and instantiates
 * the appropriate {@link MazeGenerator} based on the requested {@link GenerationAlgorithm},
 * then delegates the actual maze construction to it.
 * </p>
 */
public class MazeFactory {

    /**
     * Creates and returns a maze using the specified generation algorithm.
     *
     * @param width       the desired maze width in cells
     * @param height      the desired maze height in cells
     * @param playerCount the number of spawn points to place in the maze
     * @param algo        the algorithm to use for generation
     * @return a fully generated {@link Maze}
     * @throws IllegalArgumentException if the algorithm is not recognised
     */
    public static Maze createMaze(int width, int height, int playerCount, GenerationAlgorithm algo) {
        MazeGenerator generator;

        switch (algo) {
            case DFS:
                generator = new DFSMazeGenerator();
                break;
            case RANDOM_MERGE:
                generator = new RandomMergeMazeGenerator();
                break;
            case PRIM:
                generator = new PrimMazeGenerator();
                break;
            case RECURSIVE_DIVISION:
                generator = new RecursiveDivisionMazeGenerator();
                break;
            default:
                throw new IllegalArgumentException("Unknown generation algorithm: " + algo);
        }

        Maze maze = generator.create(width, height, playerCount);

        // The central cell must always be destructible
        // (the nuclear bomb spawn on it so it must stay accessible).
        int cx = maze.getWidth()  / 2;
        int cy = maze.getHeight() / 2;
        if (maze.getCell(cx, cy).getType() == CellType.WALL) {
            maze.getCell(cx, cy).setType(CellType.DESTRUCTIBLE_WALL);
        }

        return maze;
    }
}