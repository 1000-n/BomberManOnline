package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

/**
 * Enumerates the available maze generation algorithms.
 * Each value corresponds to a concrete {@link MazeGenerator} implementation
 * that can be instantiated via {@link MazeGeneratorFactory}.
 */
public enum GenerationAlgorithm {

    /** Recursive backtracker (depth-first search). Produces long, winding corridors. */
    DFS,

    /** Random edge merging (Kruskal-based). Produces more uniform, unbiased mazes. */
    RANDOM_MERGE,

    /** Prim's algorithm. Produces mazes with many short dead ends and a dense branching structure. */
    PRIM,

    /** Recursive division. Produces mazes with a distinct room-and-corridor feel. */
    RECURSIVE_DIVISION
}