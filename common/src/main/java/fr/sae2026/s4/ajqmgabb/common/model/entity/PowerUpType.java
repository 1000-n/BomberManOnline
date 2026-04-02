package fr.sae2026.s4.ajqmgabb.common.model.entity;

/**
 * Defines the available power-up types and the effect each one applies to a player upon collection.
 */
public enum PowerUpType {

    /** Doubles the player's movement speed for {@link PowerUp#SPEED_BOOST_DURATION_MS} milliseconds. */
    SPEED_BOOST {
        @Override
        public void apply(Player player, long nowMs) {
            player.activateSpeedBoost(nowMs + PowerUp.SPEED_BOOST_DURATION_MS);
        }
    },

    /** Restores 1 health point to the player, capped at their maximum. */
    EXTRA_HEART {
        @Override
        public void apply(Player player, long nowMs) {
            player.gainHp(1);
        }
    },

    /** Grants full invincibility for {@link PowerUp#STAR_DURATION_MS} milliseconds. */
    STAR {
        @Override
        public void apply(Player player, long nowMs) {
            player.activateStar(nowMs + PowerUp.STAR_DURATION_MS);
        }
    };

    /**
     * Applies this power-up's effect to the given player.
     *
     * @param player the player who collected the power-up
     * @param nowMs  the current game time in milliseconds
     */
    public abstract void apply(Player player, long nowMs);
}