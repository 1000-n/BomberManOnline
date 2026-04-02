package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NuclearBombTest {

    private Maze maze;

    @BeforeEach
    void setUp() {
        // Maze 11x11 tout ouvert
        maze = new Maze(11, 11);
        for (int x = 0; x < 11; x++)
            for (int y = 0; y < 11; y++)
                maze.getCell(x, y).setType(CellType.FLOOR);
    }

    // -----------------------------------------------------------------------
    // État initial
    // -----------------------------------------------------------------------

    @Test
    void newBombNotActivatedNotExploded() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        assertFalse(nb.isActivated());
        assertFalse(nb.hasExploded());
    }

    @Test
    void updateReturnsNullWhenNotActivated() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        assertNull(nb.update(99_999L, maze, List.of()));
    }

    @Test
    void countdownRemainingEqualsFullBeforeActivation() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        assertEquals(NuclearBomb.COUNTDOWN_MS, nb.getCountdownRemainingMs(0L));
    }

    // -----------------------------------------------------------------------
    // spawnAtCenter
    // -----------------------------------------------------------------------

    @Test
    void spawnAtCenterPlacesBombAtCenter() {
        NuclearBomb nb = NuclearBomb.spawnAtCenter(maze);
        assertEquals(maze.getWidth()  / 2, nb.getX());
        assertEquals(maze.getHeight() / 2, nb.getY());
    }

    // -----------------------------------------------------------------------
    // tryActivate
    // -----------------------------------------------------------------------

    @Test
    void tryActivateWithPlayerOnCellActivates() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5);
        nb.tryActivate(List.of(p), 1000L);
        assertTrue(nb.isActivated());
    }

    @Test
    void tryActivateWithPlayerElsewhereDoesNotActivate() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 2, 2);
        nb.tryActivate(List.of(p), 1000L);
        assertFalse(nb.isActivated());
    }

    @Test
    void tryActivateWithDeadPlayerDoesNotActivate() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5, 1, 3, 2, 1000L);
        p.setHp(0);
        nb.tryActivate(List.of(p), 1000L);
        assertFalse(nb.isActivated());
    }

    @Test
    void tryActivateIgnoredWhenAlreadyActivated() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p1 = new Player(1, 5, 5);
        nb.tryActivate(List.of(p1), 1000L);
        assertTrue(nb.isActivated());
        // Deuxième activation ne doit pas modifier activatedAt
        Player p2 = new Player(2, 5, 5);
        nb.tryActivate(List.of(p2), 5000L); // no effect
        // Countdown toujours basé sur l'activation initiale
        long remaining = nb.getCountdownRemainingMs(1000L + NuclearBomb.COUNTDOWN_MS / 2);
        assertTrue(remaining > 0 && remaining <= NuclearBomb.COUNTDOWN_MS / 2 + 1);
    }

    // -----------------------------------------------------------------------
    // Countdown et explosion
    // -----------------------------------------------------------------------

    @Test
    void updateReturnsNullBeforeCountdownExpires() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5);
        nb.tryActivate(List.of(p), 0L);
        assertNull(nb.update(NuclearBomb.COUNTDOWN_MS - 1, maze, List.of(p)));
        assertFalse(nb.hasExploded());
    }

    @Test
    void updateReturnsAffectedCellsAfterCountdown() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5);
        nb.tryActivate(List.of(p), 0L);
        List<int[]> cells = nb.update(NuclearBomb.COUNTDOWN_MS, maze, List.of(p));
        assertNotNull(cells);
        assertFalse(cells.isEmpty());
        assertTrue(nb.hasExploded());
    }

    @Test
    void updateReturnsNullAfterExploded() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5);
        nb.tryActivate(List.of(p), 0L);
        nb.update(NuclearBomb.COUNTDOWN_MS, maze, List.of(p)); // explose
        assertNull(nb.update(NuclearBomb.COUNTDOWN_MS + 1000L, maze, List.of(p)));
    }

    @Test
    void explosionKillsPlayersInRadius() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player nearby = new Player(1, 5, 5); // sur la bombe
        Player far    = new Player(2, 0, 0); // probablement hors rayon
        nb.tryActivate(List.of(nearby), 0L);
        nb.update(NuclearBomb.COUNTDOWN_MS, maze, List.of(nearby, far));
        assertFalse(nearby.isAlive()); // tué
    }

    @Test
    void explosionBreaksDestructibleWalls() {
        maze.getCell(5, 6).setType(CellType.DESTRUCTIBLE_WALL);
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5);
        nb.tryActivate(List.of(p), 0L);
        nb.update(NuclearBomb.COUNTDOWN_MS, maze, List.of(p));
        // La case destructible dans le rayon doit devenir FLOOR
        assertEquals(CellType.FLOOR, maze.getCell(5, 6).getType());
    }

    @Test
    void explosionContainsCenterCell() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5);
        nb.tryActivate(List.of(p), 0L);
        List<int[]> cells = nb.update(NuclearBomb.COUNTDOWN_MS, maze, List.of(p));
        assertNotNull(cells);
        boolean containsCenter = cells.stream().anyMatch(c -> c[0] == 5 && c[1] == 5);
        assertTrue(containsCenter);
    }

    @Test
    void countdownRemainingDecreasesAfterActivation() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5);
        nb.tryActivate(List.of(p), 0L);
        long r1 = nb.getCountdownRemainingMs(1000L);
        long r2 = nb.getCountdownRemainingMs(2000L);
        assertTrue(r1 > r2);
    }

    @Test
    void countdownRemainingIsZeroAfterExplosion() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5);
        nb.tryActivate(List.of(p), 0L);
        nb.update(NuclearBomb.COUNTDOWN_MS, maze, List.of(p));
        assertEquals(0, nb.getCountdownRemainingMs(NuclearBomb.COUNTDOWN_MS + 5000L));
    }
}
