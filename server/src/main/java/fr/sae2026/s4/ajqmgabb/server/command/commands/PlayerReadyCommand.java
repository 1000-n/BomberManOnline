package fr.sae2026.s4.ajqmgabb.server.command.commands;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.messages.PlayerReadyMessage;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.Server;
import fr.sae2026.s4.ajqmgabb.server.command.MessageCommand;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;

/** Met à jour le statut "prêt" du joueur dans son salon. */
public class PlayerReadyCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler handler, Server server) {
        PlayerReadyMessage msg = (PlayerReadyMessage) message;
        Lobby lobby = server.getLobbyManager().getLobbyOf(handler);
        if (lobby == null) return;

        lobby.setReady(handler, msg.ready());
        // TODO: si tous prêts → démarrer le compte à rebours
    }
}
