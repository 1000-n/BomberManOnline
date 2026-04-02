package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.List;

/**
 * Utility class that places player spawn points in a generated maze,
 * maximising the distance between them.
 * <p>
 * Farthest-point algorithm:
 * <ol>
 *   <li>Seed: the first passable floor cell (top-left corner, always {@code (1,1)} after generation).</li>
 *   <li>At each step, find the floor cell with the greatest minimum Manhattan distance
 *       to all already-placed spawns.</li>
 *   <li>Repeat until {@code playerCount} spawns have been placed.</li>
 * </ol>
 * This guarantees that spawns are spread as far apart as possible regardless of their count.
 * </p>
 */
final class SpawnMaker {

    /** Non-instantiable utility class. */
    private SpawnMaker() {}

    /**
     * Places {@code playerCount} spawn points in the maze using the farthest-point algorithm.
     *
     * @param maze        the maze in which to place spawns
     * @param playerCount the number of spawn points to place (must be &gt;= 2)
     * @throws IllegalArgumentException if {@code playerCount} is less than 2
     * @throws IllegalStateException    if the maze does not contain enough floor cells
     */
    static void place(Maze maze, int playerCount) {
        if (playerCount < 2)
            throw new IllegalArgumentException("playerCount must be >= 2");

        List<Cell> floors = collectFloors(maze);
        if (floors.size() < playerCount)
            throw new IllegalStateException("Not enough FLOOR cells for " + playerCount + " spawns");

        List<Cell> spawns = new ArrayList<>(playerCount);

        // Seed: top-left passable cell — always (1,1) after maze generation
        spawns.add(floors.get(0));
        floors.get(0).setType(CellType.SPAWN);

        while (spawns.size() < playerCount) {
            Cell best = null;
            int bestDist = Integer.MIN_VALUE;

            // Pick the floor cell that is farthest from all existing spawns
            for (Cell candidate : floors) {
                if (candidate.getType() == CellType.SPAWN) continue;
                int minDist = minDistToSpawns(candidate, spawns);
                if (minDist > bestDist) {
                    bestDist = minDist;
                    best = candidate;
                }
            }

            if (best == null) break;
            best.setType(CellType.SPAWN);
            spawns.add(best);
        }
    }

    /**
     * Collects all floor cells from the maze in row-major order.
     *
     * @param maze the maze to scan
     * @return a list of all cells with type {@link CellType#FLOOR}
     */
    private static List<Cell> collectFloors(Maze maze) {
        List<Cell> list = new ArrayList<>();
        for (int y = 0; y < maze.getHeight(); y++)
            for (int x = 0; x < maze.getWidth(); x++)
                if (maze.getCell(x, y).getType() == CellType.FLOOR)
                    list.add(maze.getCell(x, y));
        return list;
    }

    /**
     * Returns the minimum Manhattan distance from {@code candidate} to any already-placed spawn.
     *
     * @param candidate the cell to evaluate
     * @param spawns    the list of already-placed spawn cells
     * @return the minimum Manhattan distance to the nearest spawn
     */
    private static int minDistToSpawns(Cell candidate, List<Cell> spawns) {
        int min = Integer.MAX_VALUE;
        for (Cell s : spawns) {
            int d = Math.abs(candidate.getX() - s.getX())
                    + Math.abs(candidate.getY() - s.getY());
            if (d < min) min = d;
        }
        return min;
    }
}