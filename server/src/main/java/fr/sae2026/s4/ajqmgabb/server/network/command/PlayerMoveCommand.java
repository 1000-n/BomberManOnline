package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.PlayerMoveMessage;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Handles {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType#PLAYER_MOVE} messages.
 * <p>
 * Enqueues the movement direction onto the game session's lock-free input queue.
 * The actual collision and position update happen on the next game-loop tick,
 * keeping all physics logic strictly on the game-loop thread.
 */
public class PlayerMoveCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null) return;
        GameSession session = lobby.getGameSession();
        if (session == null) return;
        session.enqueueMove(sender.getClientId(), ((PlayerMoveMessage) message).getDirection());
    }
}
