package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MazeGeneratorTest {

    // -----------------------------------------------------------------------
    // Helpers de vérification communes à tous les générateurs
    // -----------------------------------------------------------------------

    /**
     * Vérifie que le labyrinthe est connexe : depuis le premier spawn,
     * BFS atteint tous les autres spawns.
     */
    private static boolean isConnected(Maze maze) {
        List<Cell> spawns = maze.getSpawnPoints();
        if (spawns.size() < 2) return true;

        Cell start = spawns.get(0);
        Set<String> visited = new HashSet<>();
        Queue<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{start.getX(), start.getY()});
        visited.add(start.getX() + "," + start.getY());

        int[][] dirs = {{0,-1},{0,1},{-1,0},{1,0}};
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            for (int[] d : dirs) {
                int nx = cur[0] + d[0];
                int ny = cur[1] + d[1];
                String key = nx + "," + ny;
                if (maze.inBounds(nx, ny) && !visited.contains(key)
                        && maze.getCell(nx, ny).isPassable()) {
                    visited.add(key);
                    queue.add(new int[]{nx, ny});
                }
            }
        }
        for (Cell spawn : spawns) {
            if (!visited.contains(spawn.getX() + "," + spawn.getY())) return false;
        }
        return true;
    }

    // -----------------------------------------------------------------------
    // DFS
    // -----------------------------------------------------------------------

    @Test
    void dfsProducesOddDimensionsFromEven() {
        Maze maze = new DFSMazeGenerator(0L).create(10, 10, 2);
        // La dimension paire est arrondie à l'impair supérieur
        assertEquals(11, maze.getWidth());
        assertEquals(11, maze.getHeight());
    }

    @Test
    void dfsPreservesOddDimensions() {
        Maze maze = new DFSMazeGenerator(0L).create(13, 11, 2);
        assertEquals(13, maze.getWidth());
        assertEquals(11, maze.getHeight());
    }

    @Test
    void dfsGeneratesRequestedSpawnCount() {
        Maze maze = new DFSMazeGenerator(42L).create(13, 13, 2);
        assertEquals(2, maze.getSpawnPoints().size());
    }

    @Test
    void dfsAllSpawnsAreReachable() {
        Maze maze = new DFSMazeGenerator(7L).create(13, 13, 4);
        assertTrue(isConnected(maze));
    }

    @Test
    void dfsIsDeterministicWithSameSeed() {
        // Le constructeur Maze() place les DESTRUCTIBLE_WALL aléatoirement (sans graine),
        // donc seule la structure passable/non-passable est déterministe avec la même graine.
        long seed = 12345L;
        Maze m1 = new DFSMazeGenerator(seed).create(11, 11, 2);
        Maze m2 = new DFSMazeGenerator(seed).create(11, 11, 2);
        for (int x = 0; x < m1.getWidth(); x++)
            for (int y = 0; y < m1.getHeight(); y++)
                assertEquals(m1.getCell(x, y).isPassable(), m2.getCell(x, y).isPassable(),
                        "Différence de passabilité à (" + x + "," + y + ")");
    }

    @Test
    void dfsProducesDifferentMazesWithDifferentSeeds() {
        Maze m1 = new DFSMazeGenerator(1L).create(13, 13, 2);
        Maze m2 = new DFSMazeGenerator(99999L).create(13, 13, 2);
        boolean differs = false;
        outer:
        for (int x = 0; x < m1.getWidth(); x++)
            for (int y = 0; y < m1.getHeight(); y++)
                if (m1.getCell(x, y).getType() != m2.getCell(x, y).getType()) {
                    differs = true;
                    break outer;
                }
        assertTrue(differs, "Des graines différentes doivent produire des labyrinthes différents");
    }

    @Test
    void dfsBorderCellsAreWalls() {
        Maze maze = new DFSMazeGenerator(0L).create(11, 11, 2);
        int w = maze.getWidth();
        int h = maze.getHeight();
        for (int x = 0; x < w; x++) {
            assertEquals(CellType.WALL, maze.getCell(x, 0).getType());
            assertEquals(CellType.WALL, maze.getCell(x, h - 1).getType());
        }
        for (int y = 0; y < h; y++) {
            assertEquals(CellType.WALL, maze.getCell(0, y).getType());
            assertEquals(CellType.WALL, maze.getCell(w - 1, y).getType());
        }
    }

    // -----------------------------------------------------------------------
    // RandomMerge
    // -----------------------------------------------------------------------

    @Test
    void randomMergeGeneratesCorrectDimensions() {
        Maze maze = new RandomMergeMazeGenerator().create(11, 11, 2);
        assertTrue(maze.getWidth() >= 11);
        assertTrue(maze.getHeight() >= 11);
    }

    @Test
    void randomMergeGeneratesSpawnPoints() {
        Maze maze = new RandomMergeMazeGenerator().create(11, 11, 3);
        assertEquals(3, maze.getSpawnPoints().size());
    }

    @Test
    void randomMergeAllSpawnsReachable() {
        Maze maze = new RandomMergeMazeGenerator().create(13, 13, 4);
        assertTrue(isConnected(maze));
    }

    // -----------------------------------------------------------------------
    // MazeFactory — patron Fabrique
    // -----------------------------------------------------------------------

    @Test
    void factoryWithDfsCreatesValidMaze() {
        Maze maze = MazeFactory.createMaze(11, 11, 2, GenerationAlgorithm.DFS);
        assertNotNull(maze);
        assertEquals(2, maze.getSpawnPoints().size());
    }

    @Test
    void factoryWithRandomMergeCreatesValidMaze() {
        Maze maze = MazeFactory.createMaze(11, 11, 2, GenerationAlgorithm.RANDOM_MERGE);
        assertNotNull(maze);
        assertEquals(2, maze.getSpawnPoints().size());
    }

    @Test
    void factoryWithPrimCreatesValidMaze() {
        Maze maze = MazeFactory.createMaze(11, 11, 2, GenerationAlgorithm.PRIM);
        assertNotNull(maze);
        assertEquals(2, maze.getSpawnPoints().size());
    }

    @Test
    void factoryWithRecursiveDivisionCreatesValidMaze() {
        Maze maze = MazeFactory.createMaze(11, 11, 2, GenerationAlgorithm.RECURSIVE_DIVISION);
        assertNotNull(maze);
        assertEquals(2, maze.getSpawnPoints().size());
    }
}
