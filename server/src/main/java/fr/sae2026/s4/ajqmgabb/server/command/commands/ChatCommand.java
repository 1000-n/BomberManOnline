package fr.sae2026.s4.ajqmgabb.server.command.commands;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.messages.ChatMessage;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.Server;
import fr.sae2026.s4.ajqmgabb.server.command.MessageCommand;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;

/** Relaie un message de chat à tous les membres du même salon. */
public class ChatCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler handler, Server server) {
        ChatMessage msg = (ChatMessage) message;
        Lobby lobby = server.getLobbyManager().getLobbyOf(handler);
        if (lobby != null) {
            lobby.broadcast(msg);
        }
    }
}
