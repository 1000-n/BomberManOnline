package fr.sae2026.s4.ajqmgabb.server.command.commands;

import fr.sae2026.s4.ajqmgabb.common.logger.Logger;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.messages.ErrorMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.JoinLobbyMessage;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.Server;
import fr.sae2026.s4.ajqmgabb.server.command.MessageCommand;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;

/** Traite la demande d'un client de rejoindre un salon. */
public class JoinLobbyCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler handler, Server server) {
        JoinLobbyMessage msg = (JoinLobbyMessage) message;
        Lobby lobby = server.getLobbyManager().getLobby(msg.lobbyId());

        if (lobby == null) {
            handler.send(new ErrorMessage(ErrorMessage.LOBBY_FULL, "Salon introuvable"));
            return;
        }
        if (!lobby.canJoin()) {
            String code = lobby.isStarted() ? ErrorMessage.LOBBY_STARTED : ErrorMessage.LOBBY_FULL;
            handler.send(new ErrorMessage(code, "Impossible de rejoindre ce salon"));
            return;
        }

        handler.setPseudo(msg.pseudo());
        lobby.addPlayer(handler);
        Logger.getInstance().info(msg.pseudo() + " a rejoint le salon " + lobby.getName());

        // Confirmer au client qu'il a rejoint (déclenche la navigation côté client)
        handler.send(new JoinLobbyMessage(msg.lobbyId(), msg.pseudo()));

        // Notifier tous les clients de la mise à jour du salon
        server.broadcastLobbyUpdate(lobby);
    }
}
