package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.ChatMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/** Commande CHAT_MESSAGE : relaie le message à tous les membres du salon. */
public class ChatCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        ChatMessage msg   = (ChatMessage) message;
        Lobby       lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null) return;

        ChatMessage broadcast = new ChatMessage(sender.getPseudo(), msg.getContent());
        lobby.broadcast(broadcast);
        Logger.getInstance().info("[Chat][" + lobby.getName() + "] "
                + sender.getPseudo() + " : " + msg.getContent());
    }
}
