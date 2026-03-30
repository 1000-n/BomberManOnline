package fr.sae2026.s4.ajqmgabb.server.command.commands;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.Server;
import fr.sae2026.s4.ajqmgabb.server.command.MessageCommand;

/** Traite la demande d'un client de quitter son salon actuel. */
public class LeaveLobbyCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler handler, Server server) {
        server.getLobbyManager().removeFromCurrentLobby(handler);
        // TODO: notifier le salon de la mise à jour
    }
}
