package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NuclearBombExtendedTest {

    private Maze maze;

    @BeforeEach
    void setUp() {
        maze = new Maze(11, 11);
        for (int x = 0; x < 11; x++)
            for (int y = 0; y < 11; y++)
                maze.getCell(x, y).setType(CellType.FLOOR);
    }

    // -----------------------------------------------------------------------
    // fromServerState — activated = false
    // -----------------------------------------------------------------------

    @Test
    void fromServerStateInactiveRemainsNotActivated() {
        NuclearBomb nb = NuclearBomb.fromServerState(5, 5, false, 0L);
        assertFalse(nb.isActivated());
        assertFalse(nb.hasExploded());
    }

    @Test
    void fromServerStateInactiveCountdownIsFullDuration() {
        NuclearBomb nb = NuclearBomb.fromServerState(3, 7, false, 0L);
        assertEquals(NuclearBomb.COUNTDOWN_MS, nb.getCountdownRemainingMs(0L));
    }

    // -----------------------------------------------------------------------
    // fromServerState — activated = true
    // -----------------------------------------------------------------------

    @Test
    void fromServerStateActiveIsActivated() {
        NuclearBomb nb = NuclearBomb.fromServerState(5, 5, true, 3000L);
        assertTrue(nb.isActivated());
    }

    @Test
    void fromServerStateActiveHasCorrectCoords() {
        NuclearBomb nb = NuclearBomb.fromServerState(4, 6, true, 1000L);
        assertEquals(4, nb.getX());
        assertEquals(6, nb.getY());
    }

    // -----------------------------------------------------------------------
    // Explosion — mort / survie selon distance
    // -----------------------------------------------------------------------

    @Test
    void explosionDoesNotKillDeadPlayers() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player alive = new Player(1, 5, 5);
        Player dead  = new Player(2, 5, 6);
        dead.setHp(0);

        nb.tryActivate(List.of(alive), 0L);
        nb.update(NuclearBomb.COUNTDOWN_MS, maze, List.of(alive, dead));

        // Le joueur mort reste à 0 HP (pas traité par l'explosion)
        assertEquals(0, dead.getHp());
    }

    @Test
    void explosionDoesNotAffectPlayerOutsideRadius() {
        // Maze 11×11, bombe centrée en (5,5), rayon ≈4.
        // Joueur en (0,0) : dist² = 25+25=50 > 4²=16 → hors rayon → survit
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player onBomb  = new Player(1, 5, 5);
        Player farAway = new Player(2, 0, 0);

        nb.tryActivate(List.of(onBomb), 0L);
        nb.update(NuclearBomb.COUNTDOWN_MS, maze, List.of(onBomb, farAway));

        assertTrue(farAway.isAlive(), "Joueur en (0,0) doit survivre à la bombe centrée en (5,5)");
    }

    // -----------------------------------------------------------------------
    // Accesseurs
    // -----------------------------------------------------------------------

    @Test
    void gettersReturnConstructorCoords() {
        NuclearBomb nb = new NuclearBomb(3, 7);
        assertEquals(3, nb.getX());
        assertEquals(7, nb.getY());
    }

    @Test
    void countdownRemainingIsZeroAfterCountdownOverflow() {
        NuclearBomb nb = new NuclearBomb(5, 5);
        Player p = new Player(1, 5, 5);
        nb.tryActivate(List.of(p), 0L);
        // Bien après le countdown → Math.max(0, ...) = 0
        assertEquals(0L, nb.getCountdownRemainingMs(NuclearBomb.COUNTDOWN_MS + 99_999L));
    }
}
