package fr.sae2026.s4.ajqmgabb.common.model.ai;

/**
 * Represents all possible actions an AI or player can perform during a game tick.
 */
public enum Action {
    /** Move the player one cell upward. */
    MOVE_UP,
    /** Move the player one cell downward. */
    MOVE_DOWN,
    /** Move the player one cell to the right. */
    MOVE_RIGHT,
    /** Move the player one cell to the left. */
    MOVE_LEFT,
    /** Place a bomb on the player's current cell. */
    PLACE_BOMB,
    /** Do nothing this tick. */
    IDLE
}
