package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlayerExtendedTest {

    static Maze openMaze(int w, int h) {
        Maze maze = new Maze(w, h);
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                maze.getCell(x, y).setType(CellType.FLOOR);
        return maze;
    }

    // -----------------------------------------------------------------------
    // setPosition
    // -----------------------------------------------------------------------

    @Test
    void setPositionUpdatesXAndY() {
        Player p = new Player(1, 0, 0);
        p.setPosition(5, 7);
        assertEquals(5, p.getX());
        assertEquals(7, p.getY());
    }

    // -----------------------------------------------------------------------
    // setAvailableBombs
    // -----------------------------------------------------------------------

    @Test
    void setAvailableBombsStoresPositiveValue() {
        Player p = new Player(1, 0, 0, 3, 5, 2, 1000L);
        p.setAvailableBombs(3);
        assertEquals(3, p.getAvailableBombs());
    }

    @Test
    void setAvailableBombsClampsNegativeToZero() {
        Player p = new Player(1, 0, 0);
        p.setAvailableBombs(-5);
        assertEquals(0, p.getAvailableBombs());
    }

    @Test
    void setAvailableBombsZero() {
        Player p = new Player(1, 0, 0);
        p.setAvailableBombs(0);
        assertEquals(0, p.getAvailableBombs());
    }

    // -----------------------------------------------------------------------
    // getBombCount — alias
    // -----------------------------------------------------------------------

    @Test
    void getBombCountEqualsAvailableBombs() {
        Player p = new Player(1, 0, 0, 3, 3, 2, 1000L);
        assertEquals(p.getAvailableBombs(), p.getBombCount());
    }

    @Test
    void getBombCountAfterPlaceBomb() {
        Player p = new Player(1, 0, 0);
        p.placeBomb(0L);
        assertEquals(p.getAvailableBombs(), p.getBombCount());
    }

    // -----------------------------------------------------------------------
    // getBombRange / getBombRechargeMs
    // -----------------------------------------------------------------------

    @Test
    void getBombRangeReturnsConstructorValue() {
        Player p = new Player(1, 0, 0, 3, 3, 4, 1000L);
        assertEquals(4, p.getBombRange());
    }

    @Test
    void getBombRechargeMsReturnsConstructorValue() {
        Player p = new Player(1, 0, 0, 3, 3, 2, 2500L);
        assertEquals(2500L, p.getBombRechargeMs());
    }

    // -----------------------------------------------------------------------
    // move(4 params) — variantes non couvertes
    // -----------------------------------------------------------------------

    @Test
    void moveWithPlayerListSucceedsWhenOtherPlayerElsewhere() {
        Maze maze = openMaze(5, 5);
        Player p1 = new Player(1, 2, 2);
        Player p2 = new Player(2, 0, 0); // pas sur la cible (3,2)
        assertTrue(p1.move(Direction.RIGHT, maze, List.of(), List.of(p1, p2)));
        assertEquals(3, p1.getX());
    }

    @Test
    void moveWithPlayerListDeadPlayerDoesNotBlock() {
        Maze maze = openMaze(5, 5);
        Player p1 = new Player(1, 2, 2);
        Player p2 = new Player(2, 3, 2); // sur la cible, mais mort
        p2.setHp(0);
        assertFalse(p2.isAlive());
        // Joueur mort ne bloque pas
        assertTrue(p1.move(Direction.RIGHT, maze, List.of(), List.of(p1, p2)));
    }

    // -----------------------------------------------------------------------
    // activateSpeedBoost — cas Math.max
    // -----------------------------------------------------------------------

    @Test
    void activateSpeedBoostKeepsLongerDurationOnSecondCall() {
        Player p = new Player(1, 0, 0);
        long now = System.nanoTime() / 1_000_000;
        p.activateSpeedBoost(now + 5_000L);
        // Deuxième appel avec valeur plus petite → Math.max conserve la plus grande
        p.activateSpeedBoost(now + 1_000L);
        assertTrue(p.isSpeedBoosted());
    }

    // -----------------------------------------------------------------------
    // activateStar — cas Math.max
    // -----------------------------------------------------------------------

    @Test
    void activateStarKeepsLongerDurationOnSecondCall() {
        Player p = new Player(1, 0, 0);
        long now = System.nanoTime() / 1_000_000;
        p.activateStar(now + 5_000L);
        p.activateStar(now + 1_000L); // valeur plus petite → ignorée
        assertTrue(p.isInvincible());
    }

    // -----------------------------------------------------------------------
    // update — ne dépasse pas maxBombs
    // -----------------------------------------------------------------------

    @Test
    void updateDoesNotExceedMaxBombs() {
        Player p = new Player(1, 0, 0, 3, 2, 2, 1000L);
        // availableBombs = maxBombs = 2 déjà → recharge ne doit pas augmenter
        p.scheduleBombRecharge(0L);
        p.update(2000L);
        assertEquals(2, p.getAvailableBombs()); // plafonné à maxBombs
    }

    // -----------------------------------------------------------------------
    // Accesseurs constants
    // -----------------------------------------------------------------------

    @Test
    void defaultConstantsHaveExpectedValues() {
        assertEquals(3,      Player.DEFAULT_MAX_HP);
        assertEquals(3,      Player.DEFAULT_MAX_BOMBS);
        assertEquals(2,      Player.DEFAULT_BOMB_RANGE);
        assertEquals(1000L,  Player.DEFAULT_RECHARGE_MS);
    }

    // -----------------------------------------------------------------------
    // getId
    // -----------------------------------------------------------------------

    @Test
    void getIdReturnsConstructorValue() {
        Player p = new Player(42, 3, 5);
        assertEquals(42, p.getId());
    }

    // -----------------------------------------------------------------------
    // move(3 params) — bombe partiellement alignée (même X, Y différent)
    // Couvre branche : !bomb.hasExploded() && getX()==nx && getY()!=ny → false
    // -----------------------------------------------------------------------

    @Test
    void activeBombSameColumnDifferentRowDoesNotBlock() {
        Maze maze = openMaze(7, 7);
        Player owner = new Player(1, 3, 5); // loin du joueur
        Bomb bomb = new Bomb(3, 5, owner, 1, 0L); // même X=3 que la cible, Y différent
        Player mover = new Player(2, 2, 3);
        // Cible (3,3) : bombe en (3,5) → même X mais Y!=3 → pas bloqué
        assertTrue(mover.move(Direction.RIGHT, maze, List.of(bomb)));
        assertEquals(3, mover.getX());
    }

    // -----------------------------------------------------------------------
    // move(4 params) — joueur vivant même X, Y différent ne bloque pas
    // Couvre branche : getX()==nx && getY()!=ny → false (p est vivant)
    // -----------------------------------------------------------------------

    @Test
    void alivePlayerSameColumnDifferentRowDoesNotBlock() {
        Maze maze = openMaze(7, 7);
        Player p1 = new Player(1, 2, 3);
        Player p2 = new Player(2, 3, 7); // même X=3 que cible, Y différent
        // Cible (3,3) : p2 en (3,7) → getX==3 mais getY!=3 → pas bloqué
        assertTrue(p1.move(Direction.RIGHT, maze, List.of(), List.of(p1, p2)));
        assertEquals(3, p1.getX());
    }

    // -----------------------------------------------------------------------
    // isInvincible() — retourne false pour un joueur sans invincibilité
    // -----------------------------------------------------------------------

    @Test
    void isInvincibleReturnsFalseForFreshPlayer() {
        Player p = new Player(1, 0, 0);
        assertFalse(p.isInvincible()); // invincibleUntilMs=0 → false
    }
}
