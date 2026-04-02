package fr.sae2026.s4.ajqmgabb.common.model.maze;

/**
 * Defines the possible types a {@link Cell} can have in the maze grid.
 */
public enum CellType {

    /** An indestructible wall — cannot be traversed or destroyed by explosions. */
    WALL,

    /** An open floor tile — fully traversable by players and affected by explosions. */
    FLOOR,

    /** A destructible wall — blocks movement but is destroyed after an explosion. */
    DESTRUCTIBLE_WALL,

    /** A player spawn point — treated as a floor tile for movement and collision purposes. */
    SPAWN
}