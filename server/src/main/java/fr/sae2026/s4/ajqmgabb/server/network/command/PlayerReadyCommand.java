package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Commande PLAYER_READY : délègue entièrement au patron État du salon.
 *
 * La logique de transition (countdown, GAME_INIT, ACK) est encapsulée dans
 * {@link fr.sae2026.s4.ajqmgabb.server.lobby.WaitingState} et
 * {@link fr.sae2026.s4.ajqmgabb.server.lobby.StartingState}.
 */
public class PlayerReadyCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null || lobby.isInGame()) return;
        lobby.toggleReady(sender);
    }
}
