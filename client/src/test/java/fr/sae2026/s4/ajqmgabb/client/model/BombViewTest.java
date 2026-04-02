package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires de BombView (décorateur de Bomb).
 * Aucune dépendance JavaFX.
 */
class BombViewTest {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Joueur simple pour poser une bombe. */
    private static Player owner() {
        return new Player(1, 2, 2);
    }

    /** Labyrinthe 5×5 avec un couloir horizontal centré. */
    private static Maze simpleMaze() {
        Maze maze = new Maze(5, 5);
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        maze.getCell(1, 2).setType(CellType.FLOOR);
        maze.getCell(2, 2).setType(CellType.FLOOR);
        maze.getCell(3, 2).setType(CellType.FLOOR);
        return maze;
    }

    private static BombView bomb(int variant) {
        return new BombView(2, 2, owner(), 2, 0L, variant);
    }

    // -----------------------------------------------------------------------
    // Constructeur
    // -----------------------------------------------------------------------

    @Test
    void constructorStoresVariantMod8() {
        BombView b = bomb(11); // 11 % 8 = 3
        assertEquals(3, b.getExplosionVariant());
    }

    @Test
    void constructorVariantZero() {
        BombView b = bomb(0);
        assertEquals(0, b.getExplosionVariant());
    }

    @Test
    void constructorVariantSeven() {
        BombView b = bomb(7);
        assertEquals(7, b.getExplosionVariant());
    }

    // -----------------------------------------------------------------------
    // getCurrentFrame
    // -----------------------------------------------------------------------

    @Test
    void getCurrentFrameZeroAtStart() {
        BombView b = bomb(0); // placedAt = 0, fuseDuration = 3000
        // elapsed = min(0 - 0, 2999) = 0 → ratio = 0 → frame = 0
        assertEquals(0, b.getCurrentFrame(0L));
    }

    @Test
    void getCurrentFrameMaxJustBeforeExplosion() {
        BombView b = bomb(0); // fuseDuration = 3000
        // elapsed = min(2999, 2999) = 2999 → ratio ≈ 0.9996 → frame = 27
        assertEquals(27, b.getCurrentFrame(2999L));
    }

    @Test
    void getCurrentFrameMidpoint() {
        BombView b = bomb(0); // fuseDuration = 3000, BOMB_FRAMES = 28
        // elapsed = 1500 → ratio = 0.5 → frame = 14
        assertEquals(14, b.getCurrentFrame(1500L));
    }

    // -----------------------------------------------------------------------
    // update — avant et après explosion
    // -----------------------------------------------------------------------

    @Test
    void updateReturnsNullBeforeFuseExpires() {
        Maze maze = simpleMaze();
        BombView b = bomb(2);
        // nowMs = 0 < fuseDuration (3000) → pas encore explosé
        assertNull(b.update(0L, maze, List.of()));
    }

    @Test
    void updateReturnsExplosionViewAfterFuseExpires() {
        Maze maze = simpleMaze();
        BombView b = bomb(2);
        // nowMs = 3000 >= fuseDuration → explosion
        ExplosionView ev = b.update(3000L, maze, List.of());
        assertNotNull(ev, "La bombe doit exploser après la durée de mèche");
        assertEquals(2, ev.getVariant());
    }

    @Test
    void updateReturnsNullAfterAlreadyExploded() {
        Maze maze = simpleMaze();
        BombView b = bomb(1);
        b.update(3000L, maze, List.of()); // première explosion
        // Deuxième appel → déjà explosé → null
        assertNull(b.update(4000L, maze, List.of()));
    }

    // -----------------------------------------------------------------------
    // triggerChain — force l'explosion immédiate
    // -----------------------------------------------------------------------

    @Test
    void triggerChainReturnsExplosionViewImmediately() {
        Maze maze = simpleMaze();
        BombView b = bomb(5);
        ExplosionView ev = b.triggerChain(0L, maze, List.of());
        assertNotNull(ev, "triggerChain() doit forcer l'explosion");
        assertEquals(5, ev.getVariant());
    }

    @Test
    void triggerChainReturnsNullIfAlreadyExploded() {
        Maze maze = simpleMaze();
        BombView b = bomb(3);
        b.triggerChain(0L, maze, List.of()); // explose
        assertNull(b.triggerChain(1L, maze, List.of())); // déjà explosé
    }
}
