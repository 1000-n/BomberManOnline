package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameStateTest {

    private Maze   maze;
    private Player self;
    private Player ally;
    private Player dead;

    @BeforeEach
    void setUp() {
        maze = new Maze(9, 9);
        for (int x = 0; x < 9; x++)
            for (int y = 0; y < 9; y++)
                maze.getCell(x, y).setType(CellType.FLOOR);

        self = new Player(1, 1, 1);
        ally = new Player(2, 7, 7);
        dead = new Player(3, 4, 4, 1, 3, 2, 1000L); // 1 PV
        dead.setHp(0); // tuer manuellement
    }

    // -----------------------------------------------------------------------
    // getEnemies
    // -----------------------------------------------------------------------

    @Test
    void getEnemiesExcludesSelf() {
        GameState state = new GameState(maze, List.of(self, ally), List.of());
        List<Player> enemies = state.getEnemies(self);
        assertFalse(enemies.contains(self));
        assertTrue(enemies.contains(ally));
    }

    @Test
    void getEnemiesExcludesDeadPlayers() {
        GameState state = new GameState(maze, List.of(self, ally, dead), List.of());
        List<Player> enemies = state.getEnemies(self);
        assertFalse(enemies.contains(dead));
    }

    @Test
    void getEnemiesIsEmptyWhenAlone() {
        GameState state = new GameState(maze, List.of(self), List.of());
        assertTrue(state.getEnemies(self).isEmpty());
    }

    // -----------------------------------------------------------------------
    // getActiveBombs
    // -----------------------------------------------------------------------

    @Test
    void getActiveBombsExcludesExplodedBombs() {
        Player owner = new Player(1, 3, 3);
        Bomb active   = new Bomb(2, 2, owner, 2, 0L);
        Bomb exploded = new Bomb(5, 5, owner, 2, 0L);
        exploded.update(5000L, maze, List.of(owner));
        assertTrue(exploded.hasExploded());

        GameState state = new GameState(maze, List.of(owner), List.of(active, exploded));
        List<GameState.BombInfo> bombs = state.getActiveBombs();
        assertEquals(1, bombs.size());
        assertEquals(2, bombs.get(0).x());
        assertEquals(2, bombs.get(0).y());
    }

    @Test
    void getActiveBombsIsEmptyWhenNoBombs() {
        GameState state = new GameState(maze, List.of(self), List.of());
        assertTrue(state.getActiveBombs().isEmpty());
    }

    // -----------------------------------------------------------------------
    // isPassable (sans joueur)
    // -----------------------------------------------------------------------

    @Test
    void isPassableReturnsTrueForFloor() {
        GameState state = new GameState(maze, List.of(), List.of());
        assertTrue(state.isPassable(4, 4));
    }

    @Test
    void isPassableReturnsFalseForWall() {
        maze.getCell(3, 3).setType(CellType.WALL);
        GameState state = new GameState(maze, List.of(), List.of());
        assertFalse(state.isPassable(3, 3));
    }

    @Test
    void isPassableReturnsFalseForActiveBomb() {
        Player owner = new Player(1, 1, 1);
        Bomb bomb = new Bomb(4, 4, owner, 2, 0L);
        GameState state = new GameState(maze, List.of(owner), List.of(bomb));
        assertFalse(state.isPassable(4, 4));
    }

    @Test
    void isPassableReturnsTrueAfterBombExplodes() {
        Player owner = new Player(1, 1, 1);
        Bomb bomb = new Bomb(4, 4, owner, 2, 0L);
        bomb.update(5000L, maze, List.of(owner));
        assertTrue(bomb.hasExploded());
        GameState state = new GameState(maze, List.of(owner), List.of(bomb));
        assertTrue(state.isPassable(4, 4));
    }

    @Test
    void isPassableReturnsFalseOutOfBounds() {
        GameState state = new GameState(maze, List.of(), List.of());
        assertFalse(state.isPassable(-1, 0));
        assertFalse(state.isPassable(0, -1));
        assertFalse(state.isPassable(9, 0));
    }

    // -----------------------------------------------------------------------
    // isPassable (avec collision joueur)
    // -----------------------------------------------------------------------

    @Test
    void isPassableWithSelfExcludesSelf() {
        // La case de self doit être franchissable pour self
        GameState state = new GameState(maze, List.of(self, ally), List.of());
        assertTrue(state.isPassable(self.getX(), self.getY(), self));
    }

    @Test
    void isPassableWithPlayerBlockedByOther() {
        // La case de ally est bloquée pour self
        GameState state = new GameState(maze, List.of(self, ally), List.of());
        assertFalse(state.isPassable(ally.getX(), ally.getY(), self));
    }
}
