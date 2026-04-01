package fr.sae2026.s4.ajqmgabb.common.model.entity;

public enum PowerUpType {
    SPEED_BOOST {
        @Override
        public void apply(Player player, long nowMs) {
            player.activateSpeedBoost(nowMs + PowerUp.SPEED_BOOST_DURATION_MS);
        }
    },
    EXTRA_HEART {
        @Override
        public void apply(Player player, long nowMs) {
            player.gainHp(1);
        }
    },
    STAR {
        @Override
        public void apply(Player player, long nowMs) {
            player.activateStar(nowMs + PowerUp.STAR_DURATION_MS);
        }
    };

    public abstract void apply(Player player, long nowMs);

}
