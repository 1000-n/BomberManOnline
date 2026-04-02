package fr.sae2026.s4.ajqmgabb.common.model.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BombExtendedTest {

    @Test
    void defaultConstantsHaveExpectedValues() {
        assertEquals(3000L, Bomb.DEFAULT_FUSE_MS);
        assertEquals(1000L, Bomb.DEFAULT_RECHARGE_MS);
    }

    @Test
    void getOwnerReturnsSameReference() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L);
        assertSame(owner, bomb.getOwner());
    }

    @Test
    void getPlacedAtReturnsNowMs() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 500L);
        assertEquals(500L, bomb.getPlacedAt());
    }

    @Test
    void getFuseDurationMsReturnsDefault() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L);
        assertEquals(Bomb.DEFAULT_FUSE_MS, bomb.getFuseDurationMs());
    }

    @Test
    void fullConstructorSetsCustomFuseDuration() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L, 1500L);
        assertEquals(1500L, bomb.getFuseDurationMs());
    }

    @Test
    void explosionSkipsDeadPlayer() {
        // Couvre : !player.isAlive() → continue (ligne 47 de Bomb)
        Player owner = new Player(1, 3, 3);
        Player dead  = new Player(2, 3, 3, 1, 3, 2, 1000L);
        dead.setHp(0);
        assertFalse(dead.isAlive());
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L);
        bomb.update(5000L, BombTest.openMaze(7, 7), java.util.List.of(owner, dead));
        // Le joueur mort ne doit pas avoir ses PV modifiés (déjà à 0)
        assertEquals(0, dead.getHp());
    }

    @Test
    void fullConstructorBombExplodesAtCustomFuseTime() {
        Player owner = new Player(1, 3, 3);
        Bomb bomb = new Bomb(3, 3, owner, 2, 0L, 500L);
        // Ne doit pas avoir explosé avant la mèche personnalisée
        assertNull(bomb.update(499L, BombTest.openMaze(7, 7), java.util.List.of(owner)));
        // Doit exploser à la mèche
        assertNotNull(bomb.update(500L, BombTest.openMaze(7, 7), java.util.List.of(owner)));
    }
}
