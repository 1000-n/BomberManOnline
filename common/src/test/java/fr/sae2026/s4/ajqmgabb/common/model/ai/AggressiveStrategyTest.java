package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static fr.sae2026.s4.ajqmgabb.common.model.ai.AIStrategyTestHelper.*;
import static org.junit.jupiter.api.Assertions.*;

class AggressiveStrategyTest {

    private AggressiveStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new AggressiveStrategy();
    }

    // -----------------------------------------------------------------------
    // Pas d'ennemi
    // -----------------------------------------------------------------------

    @Test
    void idleWhenNoEnemiesPresent() {
        Maze maze = corridorMaze(9, 5, 2);
        Player self = player(1, 1, 2);
        // Seul → pas d'ennemi → IDLE
        Action action = strategy.computeAction(self, state(maze, self));
        assertEquals(Action.IDLE, action);
    }

    // -----------------------------------------------------------------------
    // Déplacement vers l'ennemi (couloir → déterministe)
    // -----------------------------------------------------------------------

    @Test
    void movesRightTowardEnemyInCorridor() {
        // Couloir horizontal y=2, self à gauche, ennemi à droite
        Maze maze = corridorMaze(9, 5, 2);
        Player self  = player(1, 1, 2);
        Player enemy = player(2, 7, 2);
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        // Dans un couloir rectiligne, seul MOVE_RIGHT réduit la distance
        assertEquals(Action.MOVE_RIGHT, action);
    }

    @Test
    void movesLeftTowardEnemyInCorridor() {
        Maze maze = corridorMaze(9, 5, 2);
        Player self  = player(1, 7, 2);
        Player enemy = player(2, 1, 2);
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.MOVE_LEFT, action);
    }

    @Test
    void movesDownTowardEnemyInVerticalCorridor() {
        Maze maze = verticalCorridorMaze(5, 9, 2);
        Player self  = player(1, 2, 1);
        Player enemy = player(2, 2, 7);
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.MOVE_DOWN, action);
    }

    @Test
    void movesUpTowardEnemyInVerticalCorridor() {
        Maze maze = verticalCorridorMaze(5, 9, 2);
        Player self  = player(1, 2, 7);
        Player enemy = player(2, 2, 1);
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.MOVE_UP, action);
    }

    // -----------------------------------------------------------------------
    // Placement de bombe (distance ≤ 1)
    // -----------------------------------------------------------------------

    @Test
    void placesBombWhenAdjacentToEnemy() {
        Maze maze = corridorMaze(9, 5, 2);
        Player self  = player(1, 3, 2);
        Player enemy = player(2, 4, 2); // dist = 1
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.PLACE_BOMB, action);
    }

    @Test
    void placesBombWhenOnSameCellAsEnemy_hasBombs() {
        // dist == 0, bombes disponibles → PLACE_BOMB (car dist <= 1)
        Maze maze = corridorMaze(9, 5, 2);
        Player self  = player(1, 4, 2);
        Player enemy = player(2, 4, 2); // même case, dist = 0
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.PLACE_BOMB, action);
    }

    @Test
    void doesNotPlaceBombWhenAdjacentButNoBombAvailable() {
        Maze maze = corridorMaze(9, 5, 2);
        // maxBombs = 0 → pas de bombe
        Player self  = new Player(1, 3, 2, 3, 0, 2, 1000L);
        Player enemy = player(2, 4, 2); // dist = 1
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        // Pas de bombe → se déplace quand même (IDLE ou mouvement)
        assertNotEquals(Action.PLACE_BOMB, action);
    }

    // -----------------------------------------------------------------------
    // Gestion du danger (bombe à portée → fuite)
    // -----------------------------------------------------------------------

    @Test
    void fleesWhenBombThreatens() {
        // Open maze, bombe sur self → danger → fuite (pas PLACE_BOMB)
        Maze maze = openMaze(9, 9);
        Player self  = player(1, 4, 4);
        Player enemy = player(2, 8, 8);
        // Bombe sur la case de self, portée 3
        Bomb threat = new Bomb(4, 4, enemy, 3, 0L);
        GameState state = stateWithBombs(maze, List.of(self, enemy), List.of(threat));
        Action action = strategy.computeAction(self, state);
        // En danger → handleDanger → MOVE_* ou IDLE (mais pas PLACE_BOMB)
        assertNotEquals(Action.PLACE_BOMB, action);
    }

    @Test
    void actionIsNotIdleWhenEnemyPresentAndReachable() {
        Maze maze = openMaze(9, 9);
        Player self  = player(1, 1, 1);
        Player enemy = player(2, 7, 7); // loin, mais atteignable
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        // Doit se déplacer ou placer une bombe — jamais IDLE
        assertNotEquals(Action.IDLE, action);
    }

    // -----------------------------------------------------------------------
    // Cohérence générale
    // -----------------------------------------------------------------------

    @Test
    void actionIsAlwaysValidEnum() {
        Maze maze = openMaze(9, 9);
        Player self  = player(1, 3, 3);
        Player enemy = player(2, 6, 6);
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        Set<Action> valid = Set.of(Action.values());
        assertTrue(valid.contains(action));
    }

    @Test
    void strategyHandlesMultipleEnemiesAndTargetsNearest() {
        // Couloir horizontal, ennemi proche à droite et ennemi loin à gauche
        Maze maze = corridorMaze(13, 5, 2);
        Player self    = player(1, 6, 2);
        Player close   = player(2, 8, 2);  // 2 cases à droite
        Player farLeft = player(3, 1, 2);  // 5 cases à gauche
        Action action = strategy.computeAction(self, state(maze, self, close, farLeft));
        // L'ennemi le plus proche est à droite → MOVE_RIGHT
        assertEquals(Action.MOVE_RIGHT, action);
    }
}
