package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Handles {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType#REQUEST_LOBBY_STATE} messages.
 * <p>
 * Responds with a fresh {@link fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage}.
 * Intended for the client's {@code WaitingRoomController} to re-sync its ready-state
 * display after returning from a match (the client may have missed lobby updates
 * while it was rendering the game).
 */
public class RequestLobbyStateCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null) return;
        sender.send(lobby.buildUpdateMessage());
    }
}
