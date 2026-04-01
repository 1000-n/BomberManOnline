package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.List;

/**
 * Place les spawns dans un labyrinthe en maximisant la distance entre eux.
 *
 * Algorithme farthest-point :
 *   1. Seed initial : le coin supérieur gauche passable (1,1).
 *   2. À chaque étape, on cherche la cellule FLOOR la plus éloignée
 *      (Manhattan) de tous les spawns déjà placés.
 *   3. On répète jusqu'à avoir placé playerCount spawns.
 *
 * Résultat : les spawns sont répartis le plus loin possible les uns des autres,
 * quel que soit leur nombre.
 */
final class SpawnMaker {

    private SpawnMaker() {}

    static void place(Maze maze, int playerCount) {
        if (playerCount < 2)
            throw new IllegalArgumentException("playerCount doit être >= 2");

        List<Cell> floors = collectFloors(maze);
        if (floors.size() < playerCount)
            throw new IllegalStateException("Pas assez de cellules FLOOR pour " + playerCount + " spawns");

        List<Cell> spawns = new ArrayList<>(playerCount);

        // Seed : coin supérieur gauche (toujours (1,1) après génération)
        spawns.add(floors.get(0));
        floors.get(0).setType(CellType.SPAWN);

        while (spawns.size() < playerCount) {
            Cell best = null;
            int bestDist = Integer.MIN_VALUE;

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

    private static List<Cell> collectFloors(Maze maze) {
        List<Cell> list = new ArrayList<>();
        for (int y = 0; y < maze.getHeight(); y++)
            for (int x = 0; x < maze.getWidth(); x++)
                if (maze.getCell(x, y).getType() == CellType.FLOOR)
                    list.add(maze.getCell(x, y));
        return list;
    }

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