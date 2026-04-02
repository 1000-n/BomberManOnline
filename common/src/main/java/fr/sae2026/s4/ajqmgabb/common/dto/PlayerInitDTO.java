package fr.sae2026.s4.ajqmgabb.common.dto;

/**
 * Data Transfer Object sent by the server to all clients at the start of a game session.
 * <p>
 * Contains all the information needed to initialize a player entity on the client side:
 * identity, appearance, starting position and health. This is a "heavy" DTO meant for
 * the initialization phase only — real-time updates should use lighter DTOs.
 * </p>
 */
public class PlayerInitDTO implements NetworkMessage {
    /** Unique identifier of the player. */
    private final int id;

    /** Display name chosen by the player. */
    private final String pseudo;

    /** Identifier of the skin/sprite set chosen by the player. */
    private final int skinId;

    /** Initial X coordinate of the player on the game map. */
    private final double initialX;

    /** Initial Y coordinate of the player on the game map. */
    private final double initialY;

    /** Health points the player starts the game with. */
    private final int initialHealth;

    /**
     * Constructs a new {@code PlayerInitDTO} with all required initialization data.
     *
     * @param id            the unique identifier of the player
     * @param pseudo        the display name of the player
     * @param skinId        the identifier of the chosen skin
     * @param initialX      the starting X position on the map
     * @param initialY      the starting Y position on the map
     * @param initialHealth the number of health points at game start
     */
    public PlayerInitDTO(int id, String pseudo, int skinId, double initialX, double initialY, int initialHealth) {
        this.id = id;
        this.pseudo = pseudo;
        this.skinId = skinId;
        this.initialX = initialX;
        this.initialY = initialY;
        this.initialHealth = initialHealth;
    }

    /**
     * Returns the type identifier for this message.
     *
     * @return {@code 1}, the type constant for player initialization messages
     */
    @Override
    public int getType() {
        return 1;
    }

// Getters

    /**
     * @return the unique identifier of the player
     */
    public int getId() { return id; }

    /**
     * @return the display name of the player
     */
    public String getPseudo() { return pseudo; }

    /**
     * @return the skin identifier of the player
     */
    public int getSkinId() { return skinId; }

    /**
     * @return the initial X coordinate of the player
     */
    public double getInitialX() { return initialX; }

    /**
     * @return the initial Y coordinate of the player
     */
    public double getInitialY() { return initialY; }

    /**
     * @return the initial health points of the player
     */
    public int getInitialHealth() { return initialHealth; }
}