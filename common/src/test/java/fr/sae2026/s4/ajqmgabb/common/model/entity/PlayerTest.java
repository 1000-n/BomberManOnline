package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTest {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Labyrinthe entièrement ouvert (toutes les cases = FLOOR). */
    static Maze openMaze(int w, int h) {
        Maze maze = new Maze(w, h);
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                maze.getCell(x, y).setType(CellType.FLOOR);
        return maze;
    }

    // -----------------------------------------------------------------------
    // État initial
    // -----------------------------------------------------------------------

    @Test
    void initialHpEqualsMaxHp() {
        Player p = new Player(1, 0, 0);
        assertEquals(Player.DEFAULT_MAX_HP, p.getHp());
        assertEquals(Player.DEFAULT_MAX_HP, p.getMaxHp());
    }

    @Test
    void initialBombsEqualMaxBombs() {
        Player p = new Player(1, 0, 0);
        assertEquals(Player.DEFAULT_MAX_BOMBS, p.getMaxBombs());
        assertEquals(Player.DEFAULT_MAX_BOMBS, p.getAvailableBombs());
    }

    @Test
    void newPlayerIsAlive() {
        assertTrue(new Player(1, 0, 0).isAlive());
    }

    // -----------------------------------------------------------------------
    // Déplacement
    // -----------------------------------------------------------------------

    @Test
    void moveOntoFloorSucceeds() {
        Maze maze = openMaze(5, 5);
        Player p = new Player(1, 2, 2);
        assertTrue(p.move(Direction.RIGHT, maze, List.of()));
        assertEquals(3, p.getX());
        assertEquals(2, p.getY());
    }

    @Test
    void moveIntoWallFails() {
        Maze maze = openMaze(5, 5);
        maze.getCell(3, 2).setType(CellType.WALL);
        Player p = new Player(1, 2, 2);
        assertFalse(p.move(Direction.RIGHT, maze, List.of()));
        assertEquals(2, p.getX());
    }

    @Test
    void moveIntoDestructibleWallFails() {
        Maze maze = openMaze(5, 5);
        maze.getCell(3, 2).setType(CellType.DESTRUCTIBLE_WALL);
        Player p = new Player(1, 2, 2);
        assertFalse(p.move(Direction.RIGHT, maze, List.of()));
        assertEquals(2, p.getX());
    }

    @Test
    void moveOutOfBoundsLeftFails() {
        Maze maze = openMaze(5, 5);
        Player p = new Player(1, 0, 0);
        assertFalse(p.move(Direction.LEFT, maze, List.of()));
        assertEquals(0, p.getX());
    }

    @Test
    void moveOutOfBoundsTopFails() {
        Maze maze = openMaze(5, 5);
        Player p = new Player(1, 0, 0);
        assertFalse(p.move(Direction.UP, maze, List.of()));
        assertEquals(0, p.getY());
    }

    @Test
    void activeBombBlocksMovement() {
        Maze maze = openMaze(5, 5);
        Player owner = new Player(1, 2, 2);
        // Bombe non explosée sur la case cible
        Bomb bomb = new Bomb(3, 2, owner, 1, 0L);
        Player mover = new Player(2, 2, 2);
        assertFalse(mover.move(Direction.RIGHT, maze, List.of(bomb)));
        assertEquals(2, mover.getX());
    }

    @Test
    void explodedBombDoesNotBlockMovement() {
        Maze maze = openMaze(5, 5);
        Player owner = new Player(1, 2, 2);
        Bomb bomb = new Bomb(3, 2, owner, 1, 0L);
        // Faire exploser la bombe
        bomb.update(5000L, maze, List.of(owner));
        assertTrue(bomb.hasExploded());

        Player mover = new Player(2, 2, 2);
        assertTrue(mover.move(Direction.RIGHT, maze, List.of(bomb)));
        assertEquals(3, mover.getX());
    }

    @Test
    void playerCollisionBlocksMove() {
        Maze maze = openMaze(5, 5);
        Player p1 = new Player(1, 2, 2);
        Player p2 = new Player(2, 3, 2); // occupe la case cible
        assertFalse(p1.move(Direction.RIGHT, maze, List.of(), List.of(p1, p2)));
        assertEquals(2, p1.getX());
    }

    // -----------------------------------------------------------------------
    // Bombes
    // -----------------------------------------------------------------------

    @Test
    void placeBombDecreasesBombCount() {
        Player p = new Player(1, 2, 2);
        int before = p.getAvailableBombs();
        Bomb b = p.placeBomb(1000L);
        assertNotNull(b);
        assertEquals(before - 1, p.getAvailableBombs());
    }

    @Test
    void placeBombReturnsNullWhenNoneAvailable() {
        // maxBombs = 0
        Player p = new Player(1, 2, 2, 3, 0, 2, 1000L);
        assertNull(p.placeBomb(1000L));
    }

    @Test
    void bombRechargesAfterDelay() {
        // La recharge est programmée via scheduleBombRecharge (appelé par Bomb.explode)
        // On la déclenche directement pour tester la logique de update().
        Player p = new Player(1, 2, 2);
        p.placeBomb(0L);                   // slots : DEFAULT-1
        int after = p.getAvailableBombs();
        p.scheduleBombRecharge(0L);        // recharge programmée à t=1000
        p.update(999L);                    // pas encore
        assertEquals(after, p.getAvailableBombs());
        p.update(1001L);                   // recharge
        assertEquals(after + 1, p.getAvailableBombs());
    }

    @Test
    void multipleBombsRechargeInOrder() {
        Player p = new Player(1, 2, 2, 3, 3, 2, 1000L);
        p.placeBomb(0L);
        p.placeBomb(0L);
        int after = p.getAvailableBombs();
        p.scheduleBombRecharge(0L);   // +1 à t=1000
        p.scheduleBombRecharge(0L);   // +1 à t=1000
        p.update(1500L);              // les deux rechargent
        assertEquals(after + 2, p.getAvailableBombs());
    }

    // -----------------------------------------------------------------------
    // Dégâts et invincibilité
    // -----------------------------------------------------------------------

    @Test
    void takeDamageReducesHp() {
        Player p = new Player(1, 2, 2);
        p.takeDamage(1);
        assertEquals(Player.DEFAULT_MAX_HP - 1, p.getHp());
    }

    @Test
    void takeDamageIframesBlockImmediateSecondHit() {
        Player p = new Player(1, 2, 2);
        p.takeDamage(1);
        int hpAfterFirst = p.getHp();
        p.takeDamage(1); // protégé par les iframes
        assertEquals(hpAfterFirst, p.getHp());
    }

    @Test
    void activateStarPreventsAllDamage() {
        Player p = new Player(1, 2, 2);
        long futureMs = System.nanoTime() / 1_000_000 + 5_000L;
        p.activateStar(futureMs);
        p.takeDamage(1);
        assertEquals(Player.DEFAULT_MAX_HP, p.getHp());
    }

    @Test
    void hpCannotGoBelowZero() {
        Player p = new Player(1, 2, 2, 1, 3, 2, 1000L); // 1 HP
        p.takeDamage(10);
        assertEquals(0, p.getHp());
        assertFalse(p.isAlive());
    }

    @Test
    void gainHpClampsAtMax() {
        Player p = new Player(1, 2, 2);
        p.gainHp(100);
        assertEquals(p.getMaxHp(), p.getHp());
    }

    @Test
    void gainHpRestoresPartial() {
        Player p = new Player(1, 2, 2, 5, 3, 2, 1000L); // 5 HP max
        // Infliger des dégâts sans utiliser takeDamage (pour éviter les iframes)
        p.setHp(2);
        p.gainHp(1);
        assertEquals(3, p.getHp());
    }

    // -----------------------------------------------------------------------
    // Kill reward et bonus
    // -----------------------------------------------------------------------

    @Test
    void addBombSlotIncreasesMaxAndAvailable() {
        Player p = new Player(1, 2, 2);
        int prevMax   = p.getMaxBombs();
        int prevAvail = p.getAvailableBombs();
        p.addBombSlot();
        assertEquals(prevMax + 1, p.getMaxBombs());
        assertEquals(prevAvail + 1, p.getAvailableBombs());
    }

    @Test
    void activateSpeedBoostIsDetected() {
        Player p = new Player(1, 2, 2);
        assertFalse(p.isSpeedBoosted());
        p.activateSpeedBoost(System.nanoTime() / 1_000_000 + 5_000L);
        assertTrue(p.isSpeedBoosted());
    }

    // -----------------------------------------------------------------------
    // Synchronisation serveur
    // -----------------------------------------------------------------------

    @Test
    void syncFromServerUpdatesPositionAndHp() {
        Player p = new Player(1, 0, 0);
        p.syncFromServer(7, 3, 2);
        assertEquals(7, p.getX());
        assertEquals(3, p.getY());
        assertEquals(2, p.getHp());
    }
}
