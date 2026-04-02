package fr.sae2026.s4.ajqmgabb.common.model.entity;

/**
 * Represents a collectible power-up item placed on the map.
 * <p>
 * Available effects:
 * <ul>
 *   <li>{@code SPEED_BOOST} — doubles movement speed for 15 seconds.</li>
 *   <li>{@code EXTRA_HEART} — restores 1 health point, capped at the player's maximum.</li>
 *   <li>{@code STAR} — grants full invincibility for 5 seconds.</li>
 * </ul>
 * </p>
 * <p>
 * {@link #tryCollect} must be called every tick for each living player.
 * The effect is applied immediately upon collection.
 * </p>
 */
public class PowerUp {

    /** Duration of the speed boost effect in milliseconds. */
    static final long SPEED_BOOST_DURATION_MS = 15_000L;

    /** Duration of the star invincibility effect in milliseconds. */
    static final long STAR_DURATION_MS        =  5_000L;

    /** X coordinate of the power-up on the map. */
    private final int x, y;

    /** The type of this power-up, which determines the effect applied on collection. */
    private final PowerUpType type;

    /** Whether this power-up has already been collected by a player. */
    private boolean collected = false;

    /**
     * Constructs a new power-up at the given position with the specified type.
     *
     * @param x    the X coordinate on the map
     * @param y    the Y coordinate on the map
     * @param type the type of power-up effect
     */
    public PowerUp(int x, int y, PowerUpType type) {
        this.x = x; this.y = y; this.type = type;
    }

    /**
     * Checks whether the given player is standing on this power-up's cell.
     * If so, marks it as collected and immediately applies its effect.
     *
     * @param player the player to check
     * @param nowMs  the current game time in milliseconds
     * @return {@code true} if the power-up was collected this call, {@code false} otherwise
     */
    public boolean tryCollect(Player player, long nowMs) {
        if (collected) return false;
        if (!player.isAlive()) return false;
        if (player.getX() != x || player.getY() != y) return false;
        collected = true;
        type.apply(player, nowMs);
        return true;
    }

    /**
     * @return {@code true} if this power-up has already been collected
     */
    public boolean isCollected()    { return collected; }

    /**
     * @return the X coordinate of this power-up
     */
    public int getX()               { return x; }

    /**
     * @return the Y coordinate of this power-up
     */
    public int getY()               { return y; }

    /**
     * @return the type of this power-up
     */
    public PowerUpType getType()    { return type; }
}