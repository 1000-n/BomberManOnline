package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.ChatMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Handles {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType#CHAT_MESSAGE} messages.
 * <p>
 * Rebuilds a new {@link ChatMessage} using the server-side pseudo (not the one
 * supplied by the client) to prevent impersonation, then broadcasts it to all
 * members of the sender's lobby.
 */
public class ChatCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        ChatMessage msg   = (ChatMessage) message;
        Lobby       lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null) return;

        // Use the server-registered pseudo, not the one in the message, to prevent spoofing
        ChatMessage broadcast = new ChatMessage(sender.getPseudo(), msg.getContent());
        lobby.broadcast(broadcast);
        Logger.getInstance().info("[Chat][" + lobby.getName() + "] "
                + sender.getPseudo() + " : " + msg.getContent());
    }
}
