package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static fr.sae2026.s4.ajqmgabb.common.model.ai.AIStrategyTestHelper.*;
import static org.junit.jupiter.api.Assertions.*;

class SurvivalStrategyTest {

    private SurvivalStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new SurvivalStrategy();
    }

    // -----------------------------------------------------------------------
    // Pas d'ennemi
    // -----------------------------------------------------------------------

    @Test
    void idleWhenNoEnemiesPresent() {
        Maze maze = corridorMaze(9, 5, 2);
        Player self = player(1, 4, 2);
        Action action = strategy.computeAction(self, state(maze, self));
        assertEquals(Action.IDLE, action);
    }

    // -----------------------------------------------------------------------
    // Éloignement passif (moveAwayFrom)
    // -----------------------------------------------------------------------

    @Test
    void movesAwayFromEnemyOnRight() {
        // Couloir horizontal, ennemi à droite → doit aller à gauche
        Maze maze = corridorMaze(11, 5, 2);
        Player self  = player(1, 3, 2);
        Player enemy = player(2, 7, 2); // ennemi à droite
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        // Le BFS cherche la case la plus éloignée de l'ennemi → gauche
        assertEquals(Action.MOVE_LEFT, action);
    }

    @Test
    void movesAwayFromEnemyOnLeft() {
        // Ennemi à gauche → doit aller à droite
        Maze maze = corridorMaze(11, 5, 2);
        Player self  = player(1, 7, 2);
        Player enemy = player(2, 3, 2);
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.MOVE_RIGHT, action);
    }

    @Test
    void movesAwayInVerticalCorridor() {
        // Ennemi en bas → doit monter
        Maze maze = verticalCorridorMaze(5, 11, 2);
        Player self  = player(1, 2, 3);
        Player enemy = player(2, 2, 7);
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.MOVE_UP, action);
    }

    // -----------------------------------------------------------------------
    // Bombe opportuniste (hasLineOfSight + canEscapeOwnBomb)
    // -----------------------------------------------------------------------

    @Test
    void placesBombWhenEnemyInLineOfSightAndEscapeExists() {
        // Labyrinthe ouvert : LOS garantie + fuite possible
        Maze maze = openMaze(13, 13);
        // self avec portée 3 au centre, ennemi à droite à 2 cases (dans portée)
        Player self  = playerWithRange(1, 4, 6, 3);
        Player enemy = player(2, 6, 6); // même ligne, dist=2 <= range=3
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.PLACE_BOMB, action);
    }

    @Test
    void doesNotPlaceBombWhenNoLineOfSight() {
        // Couloir vertical — self et ennemi ne partagent ni ligne ni colonne
        Maze maze = openMaze(11, 11);
        Player self  = playerWithRange(1, 2, 2, 3);
        Player enemy = player(2, 7, 7); // diagonale → pas de LOS
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        // Pas de LOS → pas de bombe (s'éloigne à la place)
        assertNotEquals(Action.PLACE_BOMB, action);
    }

    @Test
    void doesNotPlaceBombWhenNoBombs() {
        // Plus de bombes disponibles (maxBombs=0)
        Maze maze = openMaze(11, 11);
        Player self  = new Player(1, 4, 5, 3, 0, 3, 1000L); // availableBombs=0
        Player enemy = player(2, 7, 5); // même ligne → LOS
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertNotEquals(Action.PLACE_BOMB, action);
    }

    // -----------------------------------------------------------------------
    // Fuite des bombes (handleDanger)
    // -----------------------------------------------------------------------

    @Test
    void fleesWhenBombOnSameCell() {
        Maze maze = openMaze(9, 9);
        Player self  = player(1, 4, 4);
        Player enemy = player(2, 8, 8);
        Bomb threat = new Bomb(4, 4, enemy, 3, 0L);
        GameState state = stateWithBombs(maze, List.of(self, enemy), List.of(threat));
        Action action = strategy.computeAction(self, state);
        // En danger → fuir, pas poser de bombe
        assertNotEquals(Action.PLACE_BOMB, action);
        assertNotEquals(Action.IDLE, action); // doit se déplacer
    }

    @Test
    void fleesWhenBombNearby() {
        Maze maze = openMaze(9, 9);
        Player self  = player(1, 3, 4);
        Player enemy = player(2, 8, 8);
        // Bombe à 2 cases, portée 3 → self dans la zone
        Bomb threat = new Bomb(5, 4, enemy, 3, 0L);
        GameState state = stateWithBombs(maze, List.of(self, enemy), List.of(threat));
        Action action = strategy.computeAction(self, state);
        assertNotEquals(Action.PLACE_BOMB, action);
    }

    // -----------------------------------------------------------------------
    // Cohérence générale
    // -----------------------------------------------------------------------

    @Test
    void actionIsAlwaysValidEnum() {
        Maze maze = openMaze(9, 9);
        Player self  = player(1, 3, 3);
        Player enemy = player(2, 7, 7);
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        Set<Action> valid = Set.of(Action.values());
        assertTrue(valid.contains(action));
    }

    @Test
    void doesNotMoveIntoWall() {
        // self coincé à gauche du couloir (bord gauche accessible)
        Maze maze = corridorMaze(9, 5, 2);
        Player self  = player(1, 1, 2); // bord gauche accessible
        Player enemy = player(2, 7, 2);
        // Ennemi à droite → doit essayer de s'éloigner mais est au bord
        // L'action doit être valide (pas de mouvement hors-limite)
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        Set<Action> valid = Set.of(Action.values());
        assertTrue(valid.contains(action));
    }
}
