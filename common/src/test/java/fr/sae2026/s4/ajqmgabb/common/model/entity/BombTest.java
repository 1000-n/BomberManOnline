package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BombTest {

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    static Maze openMaze(int w, int h) {
        Maze maze = new Maze(w, h);
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                maze.getCell(x, y).setType(CellType.FLOOR);
        return maze;
    }

    static Player freshOwner() {
        return new Player(1, 0, 0, 3, 3, 2, 1000L);
    }

    // -----------------------------------------------------------------------
    // Minuterie
    // -----------------------------------------------------------------------

    @Test
    void doesNotExplodeBeforeFuse() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L);
        Explosion exp = bomb.update(Bomb.DEFAULT_FUSE_MS - 1, openMaze(7, 7), List.of(owner));
        assertNull(exp);
        assertFalse(bomb.hasExploded());
    }

    @Test
    void explodesExactlyAtFuseTime() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L);
        Explosion exp = bomb.update(Bomb.DEFAULT_FUSE_MS, openMaze(7, 7), List.of(owner));
        assertNotNull(exp);
        assertTrue(bomb.hasExploded());
    }

    @Test
    void doesNotExplodeTwice() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L);
        bomb.update(5000L, openMaze(7, 7), List.of(owner));
        Explosion second = bomb.update(6000L, openMaze(7, 7), List.of(owner));
        assertNull(second);
    }

    // -----------------------------------------------------------------------
    // Zone d'effet
    // -----------------------------------------------------------------------

    @Test
    void explosionIncludesCenterCell() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L);
        Explosion exp = bomb.update(5000L, openMaze(7, 7), List.of(owner));
        assertNotNull(exp);
        assertTrue(exp.containsCell(3, 3));
    }

    @Test
    void explosionSpreadsInAllFourDirections() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 1, 0L);
        Explosion exp = bomb.update(5000L, openMaze(7, 7), List.of(owner));
        assertNotNull(exp);
        assertTrue(exp.containsCell(3, 2)); // UP
        assertTrue(exp.containsCell(3, 4)); // DOWN
        assertTrue(exp.containsCell(2, 3)); // LEFT
        assertTrue(exp.containsCell(4, 3)); // RIGHT
    }

    @Test
    void explosionBlockedByWall() {
        Maze maze = openMaze(9, 9);
        maze.getCell(5, 3).setType(CellType.WALL); // mur à droite de la bombe
        Player owner   = new Player(1, 3, 3);
        Player blocked = new Player(2, 6, 3);      // derrière le mur
        Bomb bomb = new Bomb(3, 3, owner, 4, 0L);
        bomb.update(5000L, maze, List.of(owner, blocked));
        assertEquals(Player.DEFAULT_MAX_HP, blocked.getHp()); // indemne
    }

    @Test
    void explosionHitsDestructibleWallAndBreaksIt() {
        Maze maze = openMaze(7, 7);
        maze.getCell(4, 3).setType(CellType.DESTRUCTIBLE_WALL);
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L);
        bomb.update(5000L, maze, List.of(owner));
        // Le mur destructible doit être devenu un sol
        assertEquals(CellType.FLOOR, maze.getCell(4, 3).getType());
    }

    @Test
    void explosionDoesNotGoBeyondDestructibleWall() {
        Maze maze = openMaze(9, 9);
        maze.getCell(4, 3).setType(CellType.DESTRUCTIBLE_WALL); // à droite de (3,3)
        Player owner   = new Player(1, 3, 3);
        Player beyond  = new Player(2, 5, 3);  // derrière le mur destructible
        Bomb bomb = new Bomb(3, 3, owner, 4, 0L);
        bomb.update(5000L, maze, List.of(owner, beyond));
        assertEquals(Player.DEFAULT_MAX_HP, beyond.getHp()); // non touché
    }

    // -----------------------------------------------------------------------
    // Dégâts aux joueurs
    // -----------------------------------------------------------------------

    @Test
    void playerInRangeTakesDamage() {
        Maze maze = openMaze(7, 7);
        Player owner  = new Player(1, 1, 3); // loin du centre
        Player victim = new Player(2, 3, 3); // à portée de la bombe en (2,3)
        Bomb bomb = new Bomb(2, 3, owner, 2, 0L);
        bomb.update(5000L, maze, List.of(owner, victim));
        assertEquals(Player.DEFAULT_MAX_HP - 1, victim.getHp());
    }

    @Test
    void playerBeyondRangeNotAffected() {
        Maze maze = openMaze(9, 9);
        Player owner = new Player(1, 1, 4);
        Player far   = new Player(2, 8, 4); // distance 7, range 2
        Bomb bomb = new Bomb(1, 4, owner, 2, 0L);
        bomb.update(5000L, maze, List.of(owner, far));
        assertEquals(Player.DEFAULT_MAX_HP, far.getHp());
    }

    @Test
    void killRewardGivesOwnerBombSlot() {
        Maze maze = openMaze(9, 9);
        // Victim avec 1 PV, placé à portée de la bombe
        Player owner  = new Player(1, 1, 4, 3, 3, 2, 1000L);
        Player victim = new Player(2, 3, 4, 1, 3, 2, 1000L); // 1 PV
        int prevMax = owner.getMaxBombs();
        Bomb bomb = new Bomb(2, 4, owner, 2, 0L);
        bomb.update(5000L, maze, List.of(owner, victim));
        assertFalse(victim.isAlive());
        assertEquals(prevMax + 1, owner.getMaxBombs()); // emplacement bonus
    }

    @Test
    void ownerDeathDoesNotGrantKillReward() {
        Maze maze = openMaze(7, 7);
        // Owner sur la bombe avec 1 PV — suicide
        Player owner  = new Player(1, 3, 3, 1, 3, 2, 1000L);
        Player other  = new Player(2, 1, 1, 3, 3, 2, 1000L); // hors portée
        int prevMax = other.getMaxBombs();
        Bomb bomb = new Bomb(3, 3, owner, 1, 0L);
        bomb.update(5000L, maze, List.of(owner, other));
        // L'owner meurt (suicide) → pas de récompense de kill attribuée à personne
        assertFalse(owner.isAlive());
        assertEquals(prevMax, other.getMaxBombs()); // inchangé
    }

    // -----------------------------------------------------------------------
    // Déclenchement en chaîne
    // -----------------------------------------------------------------------

    @Test
    void chainTriggerIgnoresFuse() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 1, 0L); // fuse 3s
        // Déclenché à t=100 bien avant le fusible
        Explosion exp = bomb.triggerChain(100L, openMaze(7, 7), List.of(owner));
        assertNotNull(exp);
        assertTrue(bomb.hasExploded());
    }

    @Test
    void chainTriggerOnExplodedBombReturnsNull() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 1, 0L);
        bomb.update(5000L, openMaze(7, 7), List.of(owner));
        assertTrue(bomb.hasExploded());
        assertNull(bomb.triggerChain(5001L, openMaze(7, 7), List.of(owner)));
    }

    // -----------------------------------------------------------------------
    // Explosion : durée de vie
    // -----------------------------------------------------------------------

    @Test
    void explosionIsActiveRightAfterCreation() {
        Explosion exp = new Explosion(List.of(), 1000L, Explosion.DEFAULT_DURATION_MS);
        assertTrue(exp.isActive(1000L));
    }

    @Test
    void explosionIsInactiveAfterDuration() {
        Explosion exp = new Explosion(List.of(), 0L, Explosion.DEFAULT_DURATION_MS);
        assertFalse(exp.isActive(Explosion.DEFAULT_DURATION_MS));
    }
}
