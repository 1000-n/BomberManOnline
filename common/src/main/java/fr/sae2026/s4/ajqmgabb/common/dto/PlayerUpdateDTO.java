package fr.sae2026.s4.ajqmgabb.common.dto;

/**
 * Lightweight Data Transfer Object sent by the server during a game session
 * to update the position of a player in real time.
 * <p>
 * Unlike {@link PlayerInitDTO}, this DTO is intentionally minimal — it only carries
 * the player's ID and current coordinates to reduce network overhead and latency
 * during the game loop.
 * </p>
 */
public class PlayerUpdateDTO implements NetworkMessage {

    /** Unique identifier of the player being updated. */
    private final int id;

    /** Updated X coordinate of the player on the game map. */
    private final double x;

    /** Updated Y coordinate of the player on the game map. */
    private final double y;

    /**
     * Constructs a new {@code PlayerUpdateDTO} with the player's current position.
     *
     * @param id the unique identifier of the player
     * @param x  the updated X coordinate
     * @param y  the updated Y coordinate
     */
    public PlayerUpdateDTO(int id, double x, double y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    /**
     * Returns the type identifier for this message.
     *
     * @return {@code 2}, the type constant for player position update messages
     */
    @Override
    public int getType() {
        return 2;
    }

    // Getters

    /**
     * @return the unique identifier of the player
     */
    public int getId() { return id; }

    /**
     * @return the updated X coordinate of the player
     */
    public double getX() { return x; }

    /**
     * @return the updated Y coordinate of the player
     */
    public double getY() { return y; }
}