package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static fr.sae2026.s4.ajqmgabb.common.model.ai.AIStrategyTestHelper.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests des branches non couvertes d'AbstractAIStrategy :
 *  - breakReversal : alternative trouvée vs. cul-de-sac
 *  - approachNearestOrRandom : BFS réussit vs. fallback aléatoire
 *  - hasLineOfSight vertical, hors portée, bloqué par mur
 *  - canEscapeOwnBomb true / false
 *  - AggressiveStrategy.firstFreeDirection (dist==0, pas de bombe)
 */
class AbstractAIStrategyExtendedTest {

    // -----------------------------------------------------------------------
    // breakReversal — alternative trouvée (NOT cul-de-sac)
    // -----------------------------------------------------------------------

    /**
     * Dans un couloir, l'IA fait MOVE_RIGHT puis, à l'appel suivant, serait
     * tentée de faire MOVE_LEFT (demi-tour).
     * breakReversal doit trouver une alternative (MOVE_RIGHT) car la case
     * est libre, évitant l'oscillation.
     */
    @Test
    void breakReversalFindsAlternativeWhenNotDeadEnd() {
        AggressiveStrategy strategy = new AggressiveStrategy();
        Maze maze = corridorMaze(9, 5, 2);

        // Appel 1 : self à gauche, ennemi à droite → MOVE_RIGHT
        Player self1  = player(1, 1, 2);
        Player enemy1 = player(2, 7, 2);
        Action a1 = strategy.computeAction(self1, state(maze, self1, enemy1));
        assertEquals(Action.MOVE_RIGHT, a1);

        // Appel 2 : self en (4,2), ennemi à (2,2) → MOVE_LEFT serait un demi-tour
        // breakReversal doit choisir MOVE_RIGHT (case (5,2) libre) à la place
        Player self2  = player(1, 4, 2);
        Player enemy2 = player(2, 2, 2);
        Action a2 = strategy.computeAction(self2, state(maze, self2, enemy2));
        // L'alternative doit exister (pas MOVE_LEFT)
        assertNotNull(a2);
        // Dans un couloir, breakReversal devrait trouver MOVE_RIGHT comme alternative
        assertNotEquals(Action.MOVE_LEFT, a2,
                "breakReversal doit choisir une alternative au demi-tour");
    }

    // -----------------------------------------------------------------------
    // breakReversal — cul-de-sac : demi-tour forcé
    // -----------------------------------------------------------------------

    /**
     * Bord droit du couloir (x=7) : la seule issue est MOVE_LEFT.
     * Si lastMove = MOVE_RIGHT, l'action est un demi-tour mais il n'y a
     * pas d'alternative → breakReversal autorise le demi-tour (cul-de-sac).
     */
    @Test
    void breakReversalAllowsUTurnInDeadEnd() {
        AggressiveStrategy strategy = new AggressiveStrategy();
        Maze maze = corridorMaze(9, 5, 2);

        // Appel 1 : self à (1,2), ennemi à (7,2) → MOVE_RIGHT
        Player self1  = player(1, 1, 2);
        Player enemy1 = player(2, 7, 2);
        Action a1 = strategy.computeAction(self1, state(maze, self1, enemy1));
        assertEquals(Action.MOVE_RIGHT, a1);

        // Appel 2 : self au bord droit (7,2), ennemi à (1,2)
        // → handleNormal retourne MOVE_LEFT (demi-tour)
        // → breakReversal : UP/DOWN bloqués (mur), RIGHT hors-limites → cul-de-sac → MOVE_LEFT autorisé
        Player self2  = player(1, 7, 2);
        Player enemy2 = player(2, 1, 2);
        Action a2 = strategy.computeAction(self2, state(maze, self2, enemy2));
        assertEquals(Action.MOVE_LEFT, a2, "Cul-de-sac : le demi-tour doit être autorisé");
    }

    // -----------------------------------------------------------------------
    // approachNearestOrRandom — BFS réussit (chemin libre)
    // -----------------------------------------------------------------------

    @Test
    void approachNearestOrRandomUsesBfsWhenPathExists() {
        // Stratégie custom dont handleNormal retourne IDLE même avec des ennemis
        AbstractAIStrategy idleNormal = new AbstractAIStrategy() {
            @Override
            protected Action handleNormal(Player self, GameState state) {
                return Action.IDLE;
            }
        };
        Maze maze = corridorMaze(9, 5, 2);
        Player self  = player(1, 1, 2);
        Player enemy = player(2, 7, 2);
        // handleNormal → IDLE, mais enemies non vides → approachNearestOrRandom appelé
        Action action = idleNormal.computeAction(self, state(maze, self, enemy));
        // BFS trouve le chemin → MOVE_RIGHT
        assertEquals(Action.MOVE_RIGHT, action);
    }

    // -----------------------------------------------------------------------
    // approachNearestOrRandom — chemin bloqué, fallback aléatoire
    // -----------------------------------------------------------------------

    @Test
    void approachNearestOrRandomUsesRandomFallbackWhenPathBlocked() {
        AbstractAIStrategy idleNormal = new AbstractAIStrategy() {
            @Override
            protected Action handleNormal(Player self, GameState state) {
                return Action.IDLE;
            }
        };
        // Couloir divisé par un mur → chemin bloqué
        Maze maze = corridorMaze(11, 5, 2);
        maze.getCell(5, 2).setType(CellType.WALL); // mur au milieu

        Player self  = player(1, 1, 2);
        Player enemy = player(2, 9, 2); // inatteignable depuis self

        // BFS échoue → fallback : un mouvement aléatoire libre
        // self à (1,2), MOVE_RIGHT vers (2,2) est libre → action non-IDLE
        Action action = idleNormal.computeAction(self, state(maze, self, enemy));
        assertNotNull(action);
        // Dans le couloir, self peut aller à droite (jusqu'au mur)
        Set<Action> validMoves = Set.of(Action.MOVE_RIGHT, Action.MOVE_LEFT, Action.IDLE);
        assertTrue(validMoves.contains(action));
    }

    // -----------------------------------------------------------------------
    // approachNearestOrRandom — ennemi sur la même case → bfsToward IDLE immédiat
    // -----------------------------------------------------------------------

    @Test
    void approachNearestWithTargetOnSameCellFallsToRandom() {
        AbstractAIStrategy idleNormal = new AbstractAIStrategy() {
            @Override
            protected Action handleNormal(Player self, GameState state) {
                return Action.IDLE;
            }
        };
        Maze maze = openMaze(5, 5);
        Player self  = player(1, 2, 2);
        Player enemy = player(2, 2, 2); // même case → bfsToward retourne IDLE

        // BFS(self, self) → IDLE, ensuite random fallback
        Action action = idleNormal.computeAction(self, state(maze, self, enemy));
        // random fallback doit trouver au moins une direction libre dans un maze ouvert
        assertNotEquals(Action.IDLE, action);
    }

    // -----------------------------------------------------------------------
    // AggressiveStrategy — firstFreeDirection (dist==0, pas de bombes)
    // -----------------------------------------------------------------------

    @Test
    void aggressiveFirstFreeDirectionWhenSameCellNoBombs() {
        AggressiveStrategy strategy = new AggressiveStrategy();
        Maze maze = openMaze(5, 5);
        // maxBombs=0 → placeBomb impossible
        Player self  = new Player(1, 2, 2, 3, 0, 2, 1000L);
        Player enemy = player(2, 2, 2); // même case, dist=0

        // dist<=1 ET availableBombs==0 → passe à dist==0 → firstFreeDirection
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        // Doit retourner un déplacement (pas PLACE_BOMB, pas nécessairement IDLE)
        assertNotEquals(Action.PLACE_BOMB, action);
    }

    // -----------------------------------------------------------------------
    // hasLineOfSight — colonne verticale (même X, Y différents)
    // -----------------------------------------------------------------------

    @Test
    void survivalPlacesBombWithVerticalLineOfSight() {
        SurvivalStrategy strategy = new SurvivalStrategy();
        // Labyrinthe ouvert, self et ennemi dans la même colonne
        Maze maze = openMaze(13, 13);
        Player self  = playerWithRange(1, 5, 2, 4); // range=4
        Player enemy = player(2, 5, 6);             // même colonne, dist=4 <= range=4
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.PLACE_BOMB, action, "LOS verticale → PLACE_BOMB");
    }

    // -----------------------------------------------------------------------
    // hasLineOfSight — hors portée (même ligne mais dist > range)
    // -----------------------------------------------------------------------

    @Test
    void noLineOfSightWhenEnemyTooFar() {
        SurvivalStrategy strategy = new SurvivalStrategy();
        Maze maze = openMaze(15, 15);
        // range=2, ennemi à dist=5 sur la même ligne → hors portée
        Player self  = playerWithRange(1, 2, 5, 2);
        Player enemy = player(2, 7, 5); // dist = 5 > range = 2
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertNotEquals(Action.PLACE_BOMB, action, "Hors portée → pas de bombe");
    }

    // -----------------------------------------------------------------------
    // hasLineOfSight — bloqué par un mur (même ligne)
    // -----------------------------------------------------------------------

    @Test
    void noLineOfSightWhenWallBlocking() {
        SurvivalStrategy strategy = new SurvivalStrategy();
        Maze maze = openMaze(11, 11);
        maze.getCell(4, 5).setType(CellType.WALL); // mur entre self(2,5) et enemy(7,5)
        Player self  = playerWithRange(1, 2, 5, 5); // range=5
        Player enemy = player(2, 7, 5);             // même ligne, dist=5 <= range=5, mais mur
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertNotEquals(Action.PLACE_BOMB, action, "Mur bloquant → pas de LOS → pas de bombe");
    }

    // -----------------------------------------------------------------------
    // hasLineOfSight — bloqué par un mur (même colonne)
    // -----------------------------------------------------------------------

    @Test
    void noVerticalLineOfSightWhenWallBlocking() {
        SurvivalStrategy strategy = new SurvivalStrategy();
        Maze maze = openMaze(11, 11);
        maze.getCell(5, 4).setType(CellType.WALL); // mur en colonne 5
        Player self  = playerWithRange(1, 5, 2, 5);
        Player enemy = player(2, 5, 7); // même colonne, mais mur en y=4
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertNotEquals(Action.PLACE_BOMB, action, "Mur bloquant colonne → pas de LOS");
    }

    // -----------------------------------------------------------------------
    // canEscapeOwnBomb — false (corridor étroit, grande portée)
    // -----------------------------------------------------------------------

    @Test
    void survivalDoesNotBombWhenCannotEscape() {
        SurvivalStrategy strategy = new SurvivalStrategy();
        // Couloir 7 cases, range=5 → toutes les cases dans la portée → pas d'échappatoire
        Maze maze = corridorMaze(9, 5, 2);
        // self à (4,2), portée=5 — chaque cellule du couloir est à distance ≤5
        Player self  = new Player(1, 4, 2, 3, 3, 5, 1000L);
        Player enemy = player(2, 4, 2); // même case → LOS mais canEscapeOwnBomb=false
        // Pas de bombe posée car pas d'échappatoire
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertNotEquals(Action.PLACE_BOMB, action,
                "Pas d'échappatoire → SurvivalStrategy ne pose pas de bombe");
    }

    // -----------------------------------------------------------------------
    // canEscapeOwnBomb — true (labyrinthe ouvert)
    // -----------------------------------------------------------------------

    @Test
    void canEscapeOwnBombReturnsTrueInOpenMaze() {
        SurvivalStrategy strategy = new SurvivalStrategy();
        // Labyrinthe ouvert, range=2 → cellules à dist>2 existent → fuite possible → bombe posée
        Maze maze = openMaze(13, 13);
        Player self  = playerWithRange(1, 5, 5, 2); // range=2
        Player enemy = player(2, 5, 6);             // même colonne, dist=1 ≤ range=2 → LOS
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.PLACE_BOMB, action, "Fuite possible → PLACE_BOMB");
    }

    // -----------------------------------------------------------------------
    // AggressiveStrategy — firstFreeDirection dans open maze retourne un Move
    // -----------------------------------------------------------------------

    @Test
    void aggressiveFirstFreeDirectionInOpenMazeReturnsMove() {
        AggressiveStrategy strategy = new AggressiveStrategy();
        Maze maze = openMaze(7, 7);
        Player self  = new Player(1, 3, 3, 3, 0, 2, 1000L); // pas de bombes
        Player enemy = player(2, 3, 3); // même case → dist=0 → firstFreeDirection

        Action action = strategy.computeAction(self, state(maze, self, enemy));
        // Dans un labyrinthe ouvert, au moins une direction est libre
        Set<Action> moves = Set.of(
                Action.MOVE_UP, Action.MOVE_DOWN, Action.MOVE_LEFT, Action.MOVE_RIGHT);
        assertTrue(moves.contains(action), "firstFreeDirection doit retourner un mouvement valide");
    }

    // -----------------------------------------------------------------------
    // opposite(MOVE_DOWN) + breakReversal ligne 52 branche true
    // lastMove=MOVE_DOWN, next=MOVE_RIGHT (pas de demi-tour) → retour immédiat
    // -----------------------------------------------------------------------

    @Test
    void breakReversalNonReversalReturnedImmediately() {
        // Forcer les actions MOVE_DOWN puis MOVE_RIGHT.
        // MOVE_RIGHT != opposite(MOVE_DOWN)=MOVE_UP → branche true → retour immédiat.
        AbstractAIStrategy strategy = new AbstractAIStrategy() {
            int call = 0;
            @Override
            protected Action handleNormal(Player self, GameState state) {
                return (call++ == 0) ? Action.MOVE_DOWN : Action.MOVE_RIGHT;
            }
        };
        Maze maze = openMaze(7, 7);
        Player self  = player(1, 3, 3);
        Player enemy = player(2, 1, 1);

        strategy.computeAction(self, state(maze, self, enemy)); // call 1 → lastMove=MOVE_DOWN
        Action a2 = strategy.computeAction(self, state(maze, self, enemy)); // call 2 → MOVE_RIGHT ≠ MOVE_UP → branche true
        assertEquals(Action.MOVE_RIGHT, a2, "Pas de demi-tour → retour de l'action directement");
    }

    // -----------------------------------------------------------------------
    // opposite(MOVE_UP) — lastMove=MOVE_UP, next=MOVE_DOWN (demi-tour)
    // Couloir vertical : alternative MOVE_UP trouvée
    // -----------------------------------------------------------------------

    @Test
    void breakReversalCoversOppositeOfMoveUp() {
        AbstractAIStrategy strategy = new AbstractAIStrategy() {
            int call = 0;
            @Override
            protected Action handleNormal(Player self, GameState state) {
                return (call++ == 0) ? Action.MOVE_UP : Action.MOVE_DOWN;
            }
        };
        Maze maze = verticalCorridorMaze(5, 9, 2); // couloir vertical x=2
        Player self  = player(1, 2, 5);
        Player enemy = player(2, 2, 1);

        strategy.computeAction(self, state(maze, self, enemy)); // lastMove=MOVE_UP
        Action a2 = strategy.computeAction(self, state(maze, self, enemy));
        // MOVE_DOWN == opposite(MOVE_UP) → demi-tour détecté. Alternatif = MOVE_UP
        assertNotNull(a2);
        assertNotEquals(Action.MOVE_DOWN, a2, "Demi-tour évité : alternative MOVE_UP trouvée");
    }

    // -----------------------------------------------------------------------
    // opposite(MOVE_LEFT) — lastMove=MOVE_LEFT, next=MOVE_RIGHT (demi-tour)
    // Couloir horizontal : alternative trouvée
    // -----------------------------------------------------------------------

    @Test
    void breakReversalCoversOppositeOfMoveLeft() {
        AbstractAIStrategy strategy = new AbstractAIStrategy() {
            int call = 0;
            @Override
            protected Action handleNormal(Player self, GameState state) {
                return (call++ == 0) ? Action.MOVE_LEFT : Action.MOVE_RIGHT;
            }
        };
        Maze maze = corridorMaze(9, 5, 2); // couloir horizontal y=2
        Player self  = player(1, 5, 2);
        Player enemy = player(2, 3, 2);

        strategy.computeAction(self, state(maze, self, enemy)); // lastMove=MOVE_LEFT
        Action a2 = strategy.computeAction(self, state(maze, self, enemy));
        // MOVE_RIGHT == opposite(MOVE_LEFT) → demi-tour détecté. Alternative = MOVE_LEFT
        assertNotEquals(Action.MOVE_RIGHT, a2, "Demi-tour MOVE_RIGHT évité, alternative trouvée");
    }

    // -----------------------------------------------------------------------
    // approachNearestOrRandom → IDLE quand joueur cerné de murs
    // Couvre : boucle for sans return (L89), return Action.IDLE (L92)
    // -----------------------------------------------------------------------

    @Test
    void approachNearestOrRandomReturnsIdleWhenAllMovesBlocked() {
        AbstractAIStrategy idleNormal = new AbstractAIStrategy() {
            @Override
            protected Action handleNormal(Player self, GameState state) {
                return Action.IDLE;
            }
        };
        // Joueur en (1,1), toutes les cases adjacentes sont des murs
        Maze maze = new Maze(5, 5);
        maze.getCell(1, 1).setType(CellType.FLOOR);
        maze.getCell(3, 3).setType(CellType.FLOOR);

        Player self  = player(1, 1, 1);
        Player enemy = player(2, 3, 3); // ennemi inatteignable

        Action action = idleNormal.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.IDLE, action, "Cerné de murs → approachNearestOrRandom retourne IDLE");
    }

    // -----------------------------------------------------------------------
    // AggressiveStrategy.firstFreeDirection → IDLE quand cerné de murs
    // Couvre : boucle for sans return (L36/38), return Action.IDLE (L39)
    // -----------------------------------------------------------------------

    @Test
    void aggressiveFirstFreeDirectionReturnsIdleWhenAllMovesBlocked() {
        AggressiveStrategy strategy = new AggressiveStrategy();
        // Joueur en (1,1), toutes les cases adjacentes = murs, maxBombs=0
        Maze maze = new Maze(5, 5);
        maze.getCell(1, 1).setType(CellType.FLOOR);
        // Ennemi sur la même case (dist=0), pas de bombes disponibles
        Player self  = new Player(1, 1, 1, 3, 0, 2, 1000L);
        Player enemy = player(2, 1, 1);

        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.IDLE, action, "firstFreeDirection → IDLE quand cerné");
    }

    // -----------------------------------------------------------------------
    // moveAwayFrom() — bestActions.isEmpty() (L226)
    // Couvre la branche true du ternaire : pas de case atteignable → IDLE
    // -----------------------------------------------------------------------

    @Test
    void moveAwayFromReturnsIdleWhenSurroundedByWalls() {
        SurvivalStrategy strategy = new SurvivalStrategy();
        // Seule la case (2,2) de self est FLOOR ; ennemi en (0,0) inatteignable.
        // bfsMap(self, ...) ne peut pas quitter (2,2) → bestActions vide → IDLE.
        Maze maze = new Maze(5, 5); // toutes les cases WALL par défaut
        maze.getCell(2, 2).setType(CellType.FLOOR);
        maze.getCell(0, 0).setType(CellType.FLOOR); // ennemi
        Player self  = player(1, 2, 2);
        Player enemy = player(2, 0, 0);

        // handleNormal → canEscapeOwnBomb = false (cerné) → nearest != null →
        //   moveAwayFrom → bestActions.isEmpty() = true → IDLE
        Action action = strategy.computeAction(self, state(maze, self, enemy));
        assertEquals(Action.IDLE, action,
                "Cerné de murs → moveAwayFrom.bestActions vide → IDLE");
    }
}
