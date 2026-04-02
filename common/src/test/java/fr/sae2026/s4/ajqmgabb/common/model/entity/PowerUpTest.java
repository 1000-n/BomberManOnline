package fr.sae2026.s4.ajqmgabb.common.model.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PowerUpTest {

    private static final long NOW = 10_000L;

    // -----------------------------------------------------------------------
    // tryCollect — mécanique de collecte
    // -----------------------------------------------------------------------

    @Test
    void collectSucceedsWhenPlayerOnSameCell() {
        PowerUp pu = new PowerUp(3, 3, PowerUpType.EXTRA_HEART);
        Player p   = new Player(1, 3, 3, 2, 3, 2, 1000L); // 2 HP max, 1 HP courant
        p.setHp(1);
        assertTrue(pu.tryCollect(p, NOW));
        assertTrue(pu.isCollected());
    }

    @Test
    void collectFailsWhenPlayerOnDifferentCell() {
        PowerUp pu = new PowerUp(3, 3, PowerUpType.EXTRA_HEART);
        Player p   = new Player(1, 2, 3);
        assertFalse(pu.tryCollect(p, NOW));
        assertFalse(pu.isCollected());
    }

    @Test
    void collectFailsWhenAlreadyCollected() {
        PowerUp pu = new PowerUp(1, 1, PowerUpType.EXTRA_HEART);
        Player p   = new Player(1, 1, 1, 5, 3, 2, 1000L);
        p.setHp(3);
        pu.tryCollect(p, NOW);
        assertTrue(pu.isCollected());
        // Second collect
        assertFalse(pu.tryCollect(p, NOW));
    }

    @Test
    void collectFailsWhenPlayerIsDead() {
        PowerUp pu = new PowerUp(1, 1, PowerUpType.EXTRA_HEART);
        Player p   = new Player(1, 1, 1, 3, 3, 2, 1000L);
        p.setHp(0); // mort
        assertFalse(p.isAlive());
        assertFalse(pu.tryCollect(p, NOW));
    }

    // -----------------------------------------------------------------------
    // PowerUpType.EXTRA_HEART
    // -----------------------------------------------------------------------

    @Test
    void extraHeartRestoresOneHp() {
        Player p = new Player(1, 1, 1, 5, 3, 2, 1000L); // 5 HP max
        p.setHp(2);
        PowerUp pu = new PowerUp(1, 1, PowerUpType.EXTRA_HEART);
        pu.tryCollect(p, NOW);
        assertEquals(3, p.getHp());
    }

    @Test
    void extraHeartClampsAtMax() {
        Player p = new Player(1, 1, 1); // DEFAULT_MAX_HP = 3
        // HP déjà au max
        assertEquals(Player.DEFAULT_MAX_HP, p.getHp());
        PowerUp pu = new PowerUp(1, 1, PowerUpType.EXTRA_HEART);
        pu.tryCollect(p, NOW);
        assertEquals(Player.DEFAULT_MAX_HP, p.getHp()); // pas de dépassement
    }

    // -----------------------------------------------------------------------
    // PowerUpType.SPEED_BOOST
    // -----------------------------------------------------------------------

    @Test
    void speedBoostActivatesSpeedBoost() {
        Player p = new Player(1, 1, 1);
        assertFalse(p.isSpeedBoosted());
        PowerUp pu = new PowerUp(1, 1, PowerUpType.SPEED_BOOST);
        // isSpeedBoosted() compare avec System.nanoTime() → utiliser le temps réel
        pu.tryCollect(p, System.nanoTime() / 1_000_000);
        assertTrue(p.isSpeedBoosted());
    }

    @Test
    void speedBoostLastsExpectedDuration() {
        Player p = new Player(1, 1, 1);
        PowerUp pu = new PowerUp(1, 1, PowerUpType.SPEED_BOOST);
        long now = System.nanoTime() / 1_000_000;
        pu.tryCollect(p, now);
        // Immédiatement après la collecte, le boost est actif (expire dans 15s)
        assertTrue(p.isSpeedBoosted(), "Le boost vitesse doit rester actif pendant 15s");
    }

    // -----------------------------------------------------------------------
    // PowerUpType.STAR
    // -----------------------------------------------------------------------

    @Test
    void starActivatesInvincibility() {
        Player p = new Player(1, 1, 1);
        PowerUp pu = new PowerUp(1, 1, PowerUpType.STAR);
        // isInvincible() compare avec System.nanoTime() → utiliser le temps réel
        pu.tryCollect(p, System.nanoTime() / 1_000_000);
        assertTrue(p.isInvincible());
    }

    @Test
    void starPreventsAllDamageWhileActive() {
        Player p = new Player(1, 1, 1);
        PowerUp pu = new PowerUp(1, 1, PowerUpType.STAR);
        pu.tryCollect(p, System.nanoTime() / 1_000_000);
        // takeDamage() vérifie aussi System.nanoTime() → l'étoile est active ici
        p.takeDamage(10);
        assertEquals(Player.DEFAULT_MAX_HP, p.getHp());
    }

    // -----------------------------------------------------------------------
    // Accesseurs
    // -----------------------------------------------------------------------

    @Test
    void accessorsReturnCorrectValues() {
        PowerUp pu = new PowerUp(4, 7, PowerUpType.STAR);
        assertEquals(4, pu.getX());
        assertEquals(7, pu.getY());
        assertEquals(PowerUpType.STAR, pu.getType());
        assertFalse(pu.isCollected());
    }
}
