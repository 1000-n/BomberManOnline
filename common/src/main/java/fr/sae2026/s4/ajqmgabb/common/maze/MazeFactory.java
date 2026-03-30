package fr.sae2026.s4.ajqmgabb.common.maze;

import fr.sae2026.s4.ajqmgabb.common.model.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.Maze;

/**
 * Fabrique de générateurs de labyrinthe.
 *
 * <p>Pattern : <b>Fabrique (Factory)</b></p>
 *
 * <p>Usage :</p>
 * <pre>{@code
 * Maze maze = MazeFactory.create(AlgorithmType.DFS).generate(13, 11);
 * Maze maze = MazeFactory.create(AlgorithmType.KRUSKAL).generate(13, 11);
 * }</pre>
 */
public class MazeFactory {

    private MazeFactory() {}

    /**
     * Crée le générateur correspondant à l'algorithme demandé.
     *
     * @param type algorithme de génération
     * @return une instance de {@link MazeGenerator}
     */
    public static MazeGenerator create(AlgorithmType type) {
        return switch (type) {
            case DFS     -> new DFSMazeGenerator();
            case KRUSKAL -> new KruskalMazeGenerator();
        };
    }

    /**
     * Crée le générateur avec une graine aléatoire fixe (utile pour les tests ou rejouer la même carte).
     */
    public static MazeGenerator create(AlgorithmType type, long seed) {
        return switch (type) {
            case DFS     -> new DFSMazeGenerator(seed);
            case KRUSKAL -> new KruskalMazeGenerator(seed);
        };
    }

    /**
     * Raccourci : génère directement un labyrinthe avec l'algorithme DFS par défaut.
     */
    public static Maze generateDefault(int logicalCols, int logicalRows) {
        Maze maze = create(AlgorithmType.DFS).generate(logicalCols, logicalRows);
        placeSpawnPoints(maze, logicalCols, logicalRows);
        return maze;
    }

    /** Place les 4 points d'apparition dans les coins du labyrinthe. */
    private static void placeSpawnPoints(Maze maze, int logicalCols, int logicalRows) {
        int maxCol = (logicalCols - 1) * 2;
        int maxRow = (logicalRows - 1) * 2;
        maze.setCell(0,      0,      CellType.SPAWN);
        maze.setCell(maxCol, 0,      CellType.SPAWN);
        maze.setCell(0,      maxRow, CellType.SPAWN);
        maze.setCell(maxCol, maxRow, CellType.SPAWN);
    }
}
