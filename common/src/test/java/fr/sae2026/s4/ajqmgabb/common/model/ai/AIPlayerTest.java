package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AIPlayerTest {

    /** Construit un GameState vide (sans ennemis ni bombes). */
    private static GameState emptyState() {
        return new GameState(
            AIStrategyTestHelper.openMaze(5, 5),
            List.of(),
            List.of()
        );
    }

    // -----------------------------------------------------------------------
    // getPlayer
    // -----------------------------------------------------------------------

    @Test
    void getPlayerReturnsConstructorInstance() {
        Player player = AIStrategyTestHelper.player(1, 2, 2);
        AIPlayer ai = new AIPlayer((p, s) -> Action.IDLE, player);
        assertSame(player, ai.getPlayer());
    }

    // -----------------------------------------------------------------------
    // act
    // -----------------------------------------------------------------------

    @Test
    void actReturnsNonNull() {
        Player player = AIStrategyTestHelper.player(1, 2, 2);
        AIPlayer ai = new AIPlayer(new AggressiveStrategy(), player);
        assertNotNull(ai.act(emptyState()));
    }

    @Test
    void actReturnsValidActionEnum() {
        Player player = AIStrategyTestHelper.player(1, 2, 2);
        AIPlayer ai = new AIPlayer(new AggressiveStrategy(), player);
        Action result = ai.act(emptyState());
        assertNotNull(result);
        // Vérifie que le résultat appartient à l'énumération Action
        boolean found = false;
        for (Action a : Action.values()) {
            if (a == result) {
                found = true;
                break;
            }
        }
        assertTrue(found, "act() doit retourner une valeur d'Action valide");
    }

    @Test
    void actDelegatesComputationToStrategy() {
        Player player = AIStrategyTestHelper.player(1, 2, 2);
        // Stratégie lamda déterministe
        AIPlayer ai = new AIPlayer((p, s) -> Action.PLACE_BOMB, player);
        assertEquals(Action.PLACE_BOMB, ai.act(emptyState()));
    }

    // -----------------------------------------------------------------------
    // setStrategy
    // -----------------------------------------------------------------------

    @Test
    void setStrategyChangesActionResult() {
        Player player = AIStrategyTestHelper.player(1, 2, 2);
        AIPlayer ai = new AIPlayer((p, s) -> Action.IDLE, player);
        assertEquals(Action.IDLE, ai.act(emptyState()));

        ai.setStrategy((p, s) -> Action.MOVE_UP);
        assertEquals(Action.MOVE_UP, ai.act(emptyState()));
    }

    @Test
    void setStrategyReplacesPreviousStrategy() {
        Player player = AIStrategyTestHelper.player(1, 2, 2);
        AIStrategy first  = (p, s) -> Action.MOVE_LEFT;
        AIStrategy second = (p, s) -> Action.MOVE_RIGHT;

        AIPlayer ai = new AIPlayer(first, player);
        assertEquals(Action.MOVE_LEFT, ai.act(emptyState()));

        ai.setStrategy(second);
        assertEquals(Action.MOVE_RIGHT, ai.act(emptyState()));

        // Revenir à first
        ai.setStrategy(first);
        assertEquals(Action.MOVE_LEFT, ai.act(emptyState()));
    }
}
