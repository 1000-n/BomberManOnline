package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.JoinLobbyMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyManager;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.stream.Collectors;

/**
 * Handles {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType#JOIN_LOBBY} messages.
 * <p>
 * Depending on the {@code isCreateNew} flag in the message, either creates a new lobby
 * (with optional AI count and map dimensions) or joins an existing one by ID.
 * <p>
 * If the join fails (lobby full, not found, or not in {@link LobbyState#WAITING}),
 * the client receives a refreshed lobby list instead of an error message so it
 * can update its UI immediately.
 */
public class JoinLobbyCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        JoinLobbyMessage msg     = (JoinLobbyMessage) message;
        LobbyManager     manager = sender.getServer().getLobbyManager();
        Lobby            lobby;

        if (msg.isCreateNew()) {
            // Fall back to "<pseudo>'s lobby" if the client sent an empty name
            String name = msg.getLobbyName().isEmpty()
                    ? sender.getPseudo() + "'s lobby"
                    : msg.getLobbyName();
            lobby = manager.createLobby(name, msg.getAiCount());
            lobby.setWidth(msg.getWidth());
            lobby.setHeight(msg.getHeight());
            lobby.setAlgorithm(msg.getAlgorithm());
            Logger.getInstance().info("Salon créé : " + lobby.getName() + " (" + lobby.getId() + ")"
                    + (msg.getAiCount() > 0 ? " — " + msg.getAiCount() + " IA" : ""));
        } else {
            lobby = manager.getLobby(msg.getLobbyId());
        }

        if (lobby == null || !lobby.addPlayer(sender)) {
            // Lobby not found or full: send a refreshed list so the client can update its UI
            sender.send(manager.buildLobbyListMessage());
            return;
        }

        sender.setLobbyId(lobby.getId());
        Logger.getInstance().info(sender.getPseudo() + " a rejoint : " + lobby.getName());
        lobby.broadcast(lobby.buildUpdateMessage());
        sender.getServer().broadcastLobbyList();
    }
}
