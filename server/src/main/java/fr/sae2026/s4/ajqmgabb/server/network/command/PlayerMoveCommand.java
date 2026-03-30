package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.PlayerMoveMessage;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/** Commande PLAYER_MOVE : enfile le déplacement dans la boucle de jeu. */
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
