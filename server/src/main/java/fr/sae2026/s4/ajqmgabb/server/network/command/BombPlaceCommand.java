package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Handles {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType#BOMB_PLACE} messages.
 * <p>
 * Enqueues the bomb-placement request onto the game session's lock-free input queue.
 * The game loop processes it on the next tick. Early-exits if the sender is not
 * in an active session (prevents NPE when messages arrive just before/after a game).
 */
public class BombPlaceCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null) return;
        GameSession session = lobby.getGameSession();
        if (session == null) return;
        session.enqueueBombPlace(sender.getClientId());
    }
}
