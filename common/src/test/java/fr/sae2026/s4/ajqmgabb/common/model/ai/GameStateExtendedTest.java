package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameStateExtendedTest {

    private Maze maze;

    @BeforeEach
    void setUp() {
        maze = new Maze(9, 9);
        for (int x = 0; x < 9; x++)
            for (int y = 0; y < 9; y++)
                maze.getCell(x, y).setType(CellType.FLOOR);
    }

    // -----------------------------------------------------------------------
    // isPassable(x, y, self) — joueur mort ne bloque pas
    // -----------------------------------------------------------------------

    @Test
    void deadPlayerDoesNotBlockIsPassable() {
        Player self = new Player(1, 1, 1);
        Player dead = new Player(2, 3, 3, 1, 3, 2, 1000L);
        dead.setHp(0);
        assertFalse(dead.isAlive());
        GameState state = new GameState(maze, List.of(self, dead), List.of());
        // Le joueur mort ne bloque pas la case
        assertTrue(state.isPassable(dead.getX(), dead.getY(), self));
    }

    // -----------------------------------------------------------------------
    // Getters : getMaze, getPlayers, getBombs
    // -----------------------------------------------------------------------

    @Test
    void getMazeReturnsSameReference() {
        GameState state = new GameState(maze, List.of(), List.of());
        assertSame(maze, state.getMaze());
    }

    @Test
    void getPlayersReturnsSameList() {
        Player p = new Player(1, 1, 1);
        GameState state = new GameState(maze, List.of(p), List.of());
        assertEquals(1, state.getPlayers().size());
        assertSame(p, state.getPlayers().get(0));
    }

    @Test
    void getBombsReturnsSameList() {
        Player owner = new Player(1, 1, 1);
        Bomb bomb = new Bomb(2, 2, owner, 2, 0L);
        GameState state = new GameState(maze, List.of(owner), List.of(bomb));
        assertEquals(1, state.getBombs().size());
        assertSame(bomb, state.getBombs().get(0));
    }

    // -----------------------------------------------------------------------
    // BombInfo — getter range()
    // -----------------------------------------------------------------------

    @Test
    void bombInfoRangeGetterIsCovered() {
        Player owner = new Player(1, 1, 1);
        Bomb bomb = new Bomb(2, 2, owner, 3, 0L);
        GameState state = new GameState(maze, List.of(owner), List.of(bomb));
        GameState.BombInfo info = state.getActiveBombs().get(0);
        assertEquals(3, info.range());
        assertEquals(2, info.x());
        assertEquals(2, info.y());
    }
}
