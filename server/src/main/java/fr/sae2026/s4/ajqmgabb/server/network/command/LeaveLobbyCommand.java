package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyManager;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.stream.Collectors;

/**
 * Handles {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType#LEAVE_LOBBY} messages.
 * <p>
 * Removes the sender from their current lobby, then:
 * <ul>
 *   <li>Deletes the lobby if it becomes empty.</li>
 *   <li>Otherwise notifies remaining members of the updated roster.</li>
 * </ul>
 * Finally, the sender's {@code lobbyId} is cleared and the global lobby list
 * is broadcast to all clients in the main menu (including the leaving player).
 */
public class LeaveLobbyCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        String lobbyId = sender.getLobbyId();
        if (lobbyId == null) return;

        LobbyManager manager = sender.getServer().getLobbyManager();
        Lobby        lobby   = manager.getLobby(lobbyId);

        if (lobby != null) {
            lobby.removePlayer(sender);
            Logger.getInstance().info(sender.getPseudo() + " a quitté : " + lobby.getName());

            if (lobby.getPlayerCount() == 0) {
                manager.removeLobby(lobbyId);
                Logger.getInstance().info("Salon supprimé (vide) : " + lobby.getName());
            } else {
                lobby.broadcast(lobby.buildUpdateMessage());
            }
        }

        sender.setLobbyId(null);
        sender.getServer().broadcastLobbyList();
    }
}