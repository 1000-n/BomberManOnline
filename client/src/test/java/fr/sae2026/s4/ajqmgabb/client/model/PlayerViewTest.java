package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires de PlayerView (décorateur de Player).
 * Aucune dépendance JavaFX : PlayerView n'importe pas Image ni Scene.
 */
class PlayerViewTest {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Joueur en (1,1) dans un labyrinthe 5×5 avec un couloir horizontal. */
    private static Maze simpleMaze() {
        Maze maze = new Maze(5, 5);
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        maze.getCell(1, 1).setType(CellType.FLOOR);
        maze.getCell(2, 1).setType(CellType.FLOOR);
        maze.getCell(3, 1).setType(CellType.FLOOR);
        maze.getCell(1, 2).setType(CellType.FLOOR);
        return maze;
    }

    private static PlayerView player(int x, int y) {
        return new PlayerView(1, x, y, 0);
    }

    // -----------------------------------------------------------------------
    // Constructeur et état initial
    // -----------------------------------------------------------------------

    @Test
    void constructorSetsInitialState() {
        PlayerView pv = player(2, 3);
        assertEquals(2, pv.getX());
        assertEquals(3, pv.getY());
        assertEquals(0, pv.getCharId());
        assertEquals(Direction.DOWN, pv.getLastDir());
        assertEquals(0, pv.getSpriteFrame());
        assertFalse(pv.isWalking());
        // Visual position = spawn position
        assertEquals(2 * 48, pv.getVisualX(48), 0.001);
        assertEquals(3 * 48, pv.getVisualY(48), 0.001);
    }

    // -----------------------------------------------------------------------
    // setPosition — threshold
    // -----------------------------------------------------------------------

    /** Distance > THRESHOLD_GRID (1.5) → téléportation immédiate. */
    @Test
    void setPositionLargeDistanceTeleportsImmediately() {
        PlayerView pv = player(1, 1);
        pv.setPosition(5, 5); // distance = sqrt(32) ≈ 5.66 >> 1.5
        assertEquals(5 * 48, pv.getVisualX(48), 0.001);
        assertEquals(5 * 48, pv.getVisualY(48), 0.001);
    }

    /** Distance ≤ THRESHOLD_GRID → glissement (visual ne saute PAS). */
    @Test
    void setPositionSmallDistanceKeepsCurrentVisual() {
        PlayerView pv = player(1, 1);
        double initialVX = pv.getVisualX(1);
        pv.setPosition(2, 1); // distance = 1 ≤ 1.5
        // Visual reste à l'ancienne position (glissement à venir lors de update)
        assertEquals(initialVX, pv.getVisualX(1), 0.001);
        // Mais la position logique est mise à jour
        assertEquals(2, pv.getX());
    }

    /** setPosition sans déplacement (même cellule) → pas de changement de direction. */
    @Test
    void setPositionSamePositionNoDirectionChange() {
        PlayerView pv = player(2, 2);
        Direction before = pv.getLastDir();
        pv.setPosition(2, 2);
        assertEquals(before, pv.getLastDir());
    }

    // -----------------------------------------------------------------------
    // setPosition — inférence de direction
    // -----------------------------------------------------------------------

    @Test
    void setPositionInfersDirectionRight() {
        PlayerView pv = player(1, 1);
        pv.setPosition(2, 1); // dx=+1, dy=0 → RIGHT
        assertEquals(Direction.RIGHT, pv.getLastDir());
    }

    @Test
    void setPositionInfersDirectionLeft() {
        PlayerView pv = player(2, 1);
        pv.setPosition(1, 1); // dx=-1, dy=0 → LEFT
        assertEquals(Direction.LEFT, pv.getLastDir());
    }

    @Test
    void setPositionInfersDirectionDown() {
        PlayerView pv = player(1, 1);
        pv.setPosition(1, 2); // dx=0, dy=+1 → DOWN
        assertEquals(Direction.DOWN, pv.getLastDir());
    }

    @Test
    void setPositionInfersDirectionUp() {
        PlayerView pv = player(1, 2);
        pv.setPosition(1, 1); // dx=0, dy=-1 → UP
        assertEquals(Direction.UP, pv.getLastDir());
    }

    // -----------------------------------------------------------------------
    // update — avancement de la position visuelle
    // -----------------------------------------------------------------------

    @Test
    void updateAdvancesVisualTowardTarget() {
        PlayerView pv = player(1, 1);
        pv.setPosition(2, 1); // target = (2,1), visual encore en (1,1)
        double vxBefore = pv.getVisualX(1);
        pv.update(0L);  // initialise lastUpdateMs
        pv.update(100L); // avance de 100 ms
        // visualX doit avoir avancé vers 2
        assertTrue(pv.getVisualX(1) > vxBefore,
                "Visual doit avoir avancé vers la cible");
    }

    @Test
    void updateSnapsVisualToTargetWhenStepExceedsDist() {
        PlayerView pv = player(1, 1);
        pv.setPosition(2, 1); // target = (2,1)
        pv.update(0L);
        pv.update(10_000L); // step très large → snap immédiat
        assertEquals(2.0, pv.getVisualX(1), 0.001);
        assertEquals(1.0, pv.getVisualY(1), 0.001);
    }

    @Test
    void updateSetsWalkingTrueWhileMoving() {
        PlayerView pv = player(1, 1);
        pv.setPosition(2, 1); // target ≠ visual
        pv.update(0L);
        // isWalking = true tant que visual ≠ target
        assertTrue(pv.isWalking());
    }

    @Test
    void updateSetsWalkingFalseOnceAtTarget() {
        PlayerView pv = player(1, 1);
        pv.update(0L);
        // Pas de déplacement : target == visual dès le départ
        assertFalse(pv.isWalking());
    }

    @Test
    void updateAdvancesSpriteFrameWhenWalking() {
        PlayerView pv = player(1, 1);
        // distance = 1 ≤ THRESHOLD_GRID (1.5) → glissement, PAS téléportation
        pv.setPosition(2, 1);
        pv.update(0L);  // initialise lastUpdateMs = 0, isWalking = true
        int frameBefore = pv.getSpriteFrame(); // = 0
        // 41 ms > FRAME_DURATION_MS (40 ms) → frame avance
        pv.update(41L);
        assertEquals((frameBefore + 1) % 3, pv.getSpriteFrame());
    }

    @Test
    void updateDetectsDeathOnHpZero() {
        PlayerView pv = player(1, 1);
        pv.update(0L);  // prevHp = 3 (DEFAULT_MAX_HP)
        pv.setHp(0);
        pv.update(100L); // isAlive()=false → deathStartMs = 100
        assertEquals(0, pv.getDeathFrame(100L));
    }

    /**
     * Après la mort, deathStartMs est figé sur la valeur du premier tick :
     * le deuxième update ne l'écrase pas (branche !isAlive() && deathStartMs >= 0).
     */
    @Test
    void updateDeathStartSetOnlyOnce() {
        PlayerView pv = player(1, 1);
        pv.update(0L);
        pv.setHp(0);
        pv.update(100L); // deathStartMs = 100
        pv.update(200L); // deathStartMs reste à 100 (≥0, pas de réassignation)
        // getDeathFrame(200) = (200-100)/150 = 0 → frame 0
        assertEquals(0, pv.getDeathFrame(200L));
    }

    // -----------------------------------------------------------------------
    // getDeathFrame
    // -----------------------------------------------------------------------

    @Test
    void getDeathFrameReturnsZeroBeforeDeath() {
        PlayerView pv = player(1, 1);
        // deathStartMs = -1 → frame 0
        assertEquals(0, pv.getDeathFrame(0L));
    }

    @Test
    void getDeathFrameAdvancesAfterDeath() {
        PlayerView pv = player(1, 1);
        pv.update(0L);
        pv.setHp(0);
        pv.update(0L);  // deathStartMs = 0
        // 150 ms after death start → frame 1 (DEATH_FRAME_MS=150, DEATH_FRAMES=2)
        assertEquals(1, pv.getDeathFrame(150L));
    }

    @Test
    void getDeathFrameClampsAtMax() {
        PlayerView pv = player(1, 1);
        pv.update(0L);
        pv.setHp(0);
        pv.update(0L);  // deathStartMs = 0
        // Very far in the future → clamps at DEATH_FRAMES - 1 = 1
        assertEquals(1, pv.getDeathFrame(100_000L));
    }

    // -----------------------------------------------------------------------
    // wasDamagedThisTick
    // -----------------------------------------------------------------------

    @Test
    void wasDamagedThisTickFalseWhenNoChange() {
        PlayerView pv = player(1, 1);
        pv.update(0L);
        assertFalse(pv.wasDamagedThisTick());
    }

    @Test
    void wasDamagedThisTickTrueAfterDamage() {
        PlayerView pv = player(1, 1);
        pv.update(0L);   // prevHp = 3
        pv.setHp(2);
        pv.update(50L);  // hp(2) < prevHp(3) → damagedThisTick = true
        assertTrue(pv.wasDamagedThisTick());
    }

    // -----------------------------------------------------------------------
    // isVisibleThisFrame
    // -----------------------------------------------------------------------

    @Test
    void isVisibleThisFrameAlwaysTrueWhenNotInvincible() {
        PlayerView pv = player(1, 1);
        assertTrue(pv.isVisibleThisFrame(0L));
        assertTrue(pv.isVisibleThisFrame(100L));
    }

    @Test
    void isVisibleThisFrameAlternatesWhenInvincible() {
        PlayerView pv = player(1, 1);
        // activateStar jusqu'à Long.MAX_VALUE/2 → toujours invincible
        pv.activateStar(Long.MAX_VALUE / 2);
        assertTrue(pv.isInvincible());
        // nowMs=0 → (0/100)%2 = 0 → visible
        assertTrue(pv.isVisibleThisFrame(0L));
        // nowMs=100 → (100/100)%2 = 1 → invisible
        assertFalse(pv.isVisibleThisFrame(100L));
    }

    // -----------------------------------------------------------------------
    // syncFromServer
    // -----------------------------------------------------------------------

    @Test
    void syncFromServerUpdatesPositionAndHp() {
        PlayerView pv = player(1, 1);
        pv.syncFromServer(3, 4, 2);
        assertEquals(3, pv.getX());
        assertEquals(4, pv.getY());
        assertEquals(2, pv.getHp());
    }

    // -----------------------------------------------------------------------
    // move — PlayerView.move() met à jour lastDir et target
    // -----------------------------------------------------------------------

    @Test
    void moveRightUpdatesLastDir() {
        Maze maze = simpleMaze();
        PlayerView pv = player(1, 1); // (1,1) → (2,1) est FLOOR
        boolean moved = pv.move(Direction.RIGHT, maze, List.of());
        assertTrue(moved);
        assertEquals(Direction.RIGHT, pv.getLastDir());
        assertEquals(2, pv.getX()); // position logique mise à jour
    }

    @Test
    void moveIntoWallReturnsFalse() {
        Maze maze = simpleMaze(); // (0,1) est WALL
        PlayerView pv = player(1, 1);
        boolean moved = pv.move(Direction.LEFT, maze, List.of()); // (0,1) = WALL
        assertFalse(moved);
        assertEquals(1, pv.getX()); // position inchangée
    }

    // -----------------------------------------------------------------------
    // placeBomb — retour BombView
    // -----------------------------------------------------------------------

    @Test
    void placeBombReturnsBombViewWithCorrectVariant() {
        PlayerView pv = new PlayerView(1, 2, 2, 5); // charId=5
        BombView bomb = pv.placeBomb(0L);
        assertNotNull(bomb);
        assertEquals(5 % 8, bomb.getExplosionVariant());
    }

    @Test
    void placeBombReturnsNullWhenNoBombsLeft() {
        PlayerView pv = player(1, 1); // DEFAULT_MAX_BOMBS = 3
        pv.setAvailableBombs(0);
        assertNull(pv.placeBomb(0L));
    }
}
