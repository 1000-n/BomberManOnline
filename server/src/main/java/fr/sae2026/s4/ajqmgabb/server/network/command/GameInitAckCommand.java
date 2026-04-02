package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Commande GAME_INIT_ACK : enregistre l'accusé de réception.
 * La transition vers IN_GAME est gérée par {@link fr.sae2026.s4.ajqmgabb.server.lobby.StartingState}.
 */
public class GameInitAckCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null || !lobby.isStarting()) return;
        lobby.recordAck(sender);
    }
}
