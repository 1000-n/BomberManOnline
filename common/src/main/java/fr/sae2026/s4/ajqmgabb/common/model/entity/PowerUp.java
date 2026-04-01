package fr.sae2026.s4.ajqmgabb.common.model.entity;

/**
 * Objet ramassable posé sur la map.
 *
 * Effets :
 *  SPEED_BOOST — vitesse de déplacement × 2 pendant 15 s
 *  EXTRA_HEART — regagne 1 PV (plafonné au max)
 *  STAR        — invincibilité totale pendant 5 s
 *
 * tryCollect() doit être appelé chaque tick pour chaque joueur vivant.
 * L'effet est appliqué immédiatement à la collecte.
 */
public class PowerUp {

    private static final long SPEED_BOOST_DURATION_MS = 15_000L;
    private static final long STAR_DURATION_MS        =  5_000L;

    private final int       x, y;
    private final PowerUpType type;
    private boolean collected = false;

    public PowerUp(int x, int y, PowerUpType type) {
        this.x = x; this.y = y; this.type = type;
    }

    /**
     * Vérifie si le joueur est sur la case du power-up.
     * Si oui, collecte et applique l'effet. Retourne true à la collecte.
     */
    public boolean tryCollect(Player player, long nowMs) {
        if (collected) return false;
        if (!player.isAlive()) return false;
        if (player.getX() != x || player.getY() != y) return false;
        collected = true;
        switch (type) {
            case SPEED_BOOST -> player.activateSpeedBoost(nowMs + SPEED_BOOST_DURATION_MS);
            case EXTRA_HEART -> player.gainHp(1);
            case STAR        -> player.activateStar(nowMs + STAR_DURATION_MS);
        }
        return true;
    }

    public boolean    isCollected() { return collected; }
    public int        getX()        { return x; }
    public int        getY()        { return y; }
    public PowerUpType getType()    { return type; }
}
