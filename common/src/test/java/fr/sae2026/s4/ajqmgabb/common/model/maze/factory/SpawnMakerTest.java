package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpawnMakerTest {

    @Test
    void playerCountLessThanTwoThrowsIllegalArgument() {
        Maze maze = new Maze(9, 9);
        assertThrows(IllegalArgumentException.class, () -> SpawnMaker.place(maze, 1));
    }

    @Test
    void playerCountZeroThrowsIllegalArgument() {
        Maze maze = new Maze(9, 9);
        assertThrows(IllegalArgumentException.class, () -> SpawnMaker.place(maze, 0));
    }

    @Test
    void notEnoughFloorCellsThrowsIllegalState() {
        // Maze entièrement en WALL par défaut — aucune cellule FLOOR → playerCount=2 impossible
        Maze maze = new Maze(5, 5);
        assertThrows(IllegalStateException.class, () -> SpawnMaker.place(maze, 2));
    }

    @Test
    void singleFloorCellNotEnoughForTwoPlayers() {
        Maze maze = new Maze(5, 5);
        maze.getCell(1, 1).setType(CellType.FLOOR);
        assertThrows(IllegalStateException.class, () -> SpawnMaker.place(maze, 2));
    }
}
