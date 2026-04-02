package fr.sae2026.s4.ajqmgabb.server.lobby;

/**
 * Lifecycle states of a {@link Lobby}.
 * <p>
 * Normal transition flow: {@code WAITING} → {@code STARTING} → {@code IN_GAME} → {@code WAITING}
 * (reset after the game ends or if all players disconnect).
 */
public enum LobbyState {
    /** Accepting new players; ready-toggles and chat are processed normally. */
    WAITING,
    /** All players are ready; the countdown thread is running and {@code GAME_INIT_ACK} messages are expected. */
    STARTING,
    /** A {@link fr.sae2026.s4.ajqmgabb.server.game.GameSession} is actively running; player inputs are forwarded to it. */
    IN_GAME
}