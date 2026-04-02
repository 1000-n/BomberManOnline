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

class MixedStrategyTest {

    private MixedStrategy strategy; // seuil par défaut = 5

    @BeforeEach
    void setUp() {
        strategy = new MixedStrategy();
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
    // Mode agressif (distance ≤ threshold = 5)
    // -----------------------------------------------------------------------

    @Test
    void aggressiveWhenEnemyIsWithinThreshold() {
        // Couloir, ennemi à 3 cases (≤ 5) → comportement AggressiveStrategy → MOVE_RIGHT
        Maze maze = corridorMaze(11, 5, 2);
        Player self  = player(1, 3, 2);
        Player enemy = player(2, 6, 2); // dist = 3 ≤ 5
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        // AggressiveStrategy en couloir → se rapproche → MOVE_RIGHT
        assertEquals(Action.MOVE_RIGHT, action);
    }

    @Test
    void placesBombWhenAdjacentAndEscapeExists() {
        // Labyrinthe ouvert, ennemi adjacent (dist=1 ≤ threshold) → PLACE_BOMB si fuite possible
        Maze maze = openMaze(11, 11);
        Player self  = player(1, 4, 5);
        Player enemy = player(2, 5, 5); // dist = 1
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.PLACE_BOMB, action);
    }

    // -----------------------------------------------------------------------
    // Mode survie (distance > threshold = 5)
    // -----------------------------------------------------------------------

    @Test
    void survivesWhenEnemyIsFarAwayInCorridor() {
        // Ennemi à 7 cases (> 5) → SurvivalStrategy → s'éloigne
        Maze maze = corridorMaze(13, 5, 2);
        Player self  = player(1, 6, 2);
        Player enemy = player(2, 1, 2); // dist = 5, à gauche → mode survie (> threshold, 5 n'est pas >5... la condition est <= threshold)
        // dist=5 → 5 <= 5 → mode agressif; prenons dist=6
        // Ennemi à x=11, self à x=5 → dist=6 > 5 → mode survie → s'éloigne MOVE_LEFT
        Action action2;
        {
            Player self2  = player(1, 5, 2);
            Player enemy2 = player(2, 11, 2); // dist = 6 > 5
            action2 = strategy.computeAction(self2, state(maze, self2, enemy2));
        }
        // En mode survie, moveAwayFrom → MOVE_LEFT (s'éloigne de l'ennemi à droite)
        assertEquals(Action.MOVE_LEFT, action2);
    }

    @Test
    void usesCustomThreshold() {
        // Seuil = 2 : ennemi à dist=3 → mode survie (s'éloigne)
        MixedStrategy custom = new MixedStrategy(new AggressiveStrategy(), 2);
        Maze maze = corridorMaze(11, 5, 2);
        Player self  = player(1, 5, 2);
        Player enemy = player(2, 2, 2); // dist = 3 > 2 → survie → MOVE_RIGHT (s'éloigne de la gauche)
        Action action = custom.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.MOVE_RIGHT, action);
    }

    @Test
    void customThresholdEngagesAggressiveWhenClose() {
        // Seuil = 10 : ennemi à dist=4 → mode agressif → MOVE_RIGHT vers l'ennemi
        MixedStrategy custom = new MixedStrategy(new AggressiveStrategy(), 10);
        Maze maze = corridorMaze(11, 5, 2);
        Player self  = player(1, 2, 2);
        Player enemy = player(2, 6, 2); // dist = 4 ≤ 10
        Action action = custom.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.MOVE_RIGHT, action);
    }

    // -----------------------------------------------------------------------
    // Fuite des bombes (handleDanger prime sur tout)
    // -----------------------------------------------------------------------

    @Test
    void fleesWhenBombThreatensSelf() {
        Maze maze = openMaze(9, 9);
        Player self  = player(1, 4, 4);
        Player enemy = player(2, 4, 8); // dist = 4 ≤ 5 → normalement mode agressif
        // Bombe sur la case de self → handleDanger prime
        Bomb threat = new Bomb(4, 4, enemy, 3, 0L);
        GameState state = stateWithBombs(maze, List.of(self, enemy), List.of(threat));
        Action action = strategy.computeAction(self, state);
        // En danger → fuite, pas PLACE_BOMB
        assertNotEquals(Action.PLACE_BOMB, action);
        assertNotEquals(Action.IDLE, action);
    }

    // -----------------------------------------------------------------------
    // Sécurité avant bombe (vérification d'échappatoire)
    // -----------------------------------------------------------------------

    @Test
    void doesNotPlaceBombInDeadEndCorridor() {
        // Dans un cul-de-sac (1 seule case libre autour), la Mixed ne doit pas se suicider
        // Couloir étroit : self au bord (x=1), ennemi à dist=1
        // La portée de bombe par défaut est 2, donc aucune fuite possible dans 1 case
        Maze maze = corridorMaze(5, 5, 2);
        Player self  = player(1, 1, 2); // x=1 = bord gauche
        Player enemy = player(2, 2, 2); // dist=1 ≤ 5 → agressif → PLACE_BOMB?
        // canEscapeOwnBomb doit échouer → bascule vers bfsToward
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        // Soit se rapproche (MOVE_RIGHT) soit IDLE — jamais PLACE_BOMB dans ce cul-de-sac
        // (portée 2, self à x=1, seule case libre x=2 est à portée → pas d'échappatoire)
        assertNotEquals(Action.PLACE_BOMB, action);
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
    void threeStrategiesConstructorWorks() {
        // Contrôle total : whenClose=Survival, whenSafe=Aggressive
        MixedStrategy mix = new MixedStrategy(new SurvivalStrategy(), new AggressiveStrategy(), 3);
        Maze maze = openMaze(9, 9);
        Player self  = player(1, 3, 3);
        Player enemy = player(2, 7, 7);
        Action action = mix.computeAction(self, state(maze, self, enemy));
        Set<Action> valid = Set.of(Action.values());
        assertTrue(valid.contains(action));
    }
}
