package fr.sae2026.s4.ajqmgabb.server.command.commands;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.Server;
import fr.sae2026.s4.ajqmgabb.server.command.MessageCommand;

/** Enregistre l'ACK de réception d'initialisation de partie d'un client. */
public class GameInitAckCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler handler, Server server) {
        handler.setInitAcknowledged(true);
        // TODO: si tous les joueurs ont ACK → démarrer la boucle de jeu
    }
}
