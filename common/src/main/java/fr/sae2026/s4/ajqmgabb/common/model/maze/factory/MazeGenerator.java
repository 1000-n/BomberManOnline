package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

/**
 * Contract for all perfect maze generation algorithms.
 * <p>
 * A perfect maze is one where every cell is reachable from any other cell
 * (i.e. the maze is fully connected with no isolated regions).
 * </p>
 */
public interface MazeGenerator {

    /**
     * Generates a perfect maze where every cell is accessible from any other cell.
     * Width and height should be odd values for the logical cell grid to be correctly formed.
     *
     * @param width       the maze width in cells (should be odd)
     * @param height      the maze height in cells (should be odd)
     * @param playerCount the number of players in the game (must be greater than 2)
     * @return a ready-to-use {@link Maze} with spawn points placed
     */
    Maze create(int width, int height, int playerCount);
}