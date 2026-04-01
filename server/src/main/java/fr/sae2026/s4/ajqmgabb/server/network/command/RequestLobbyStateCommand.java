package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Commande REQUEST_LOBBY_STATE : répond avec l'état courant du salon.
 * Permet au WaitingRoomController de se synchroniser après un retour de partie.
 */
public class RequestLobbyStateCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null) return;
        sender.send(lobby.buildUpdateMessage());
    }
}
