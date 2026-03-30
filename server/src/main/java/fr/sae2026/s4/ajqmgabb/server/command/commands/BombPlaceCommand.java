package fr.sae2026.s4.ajqmgabb.server.command.commands;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.Server;
import fr.sae2026.s4.ajqmgabb.server.command.MessageCommand;

/** Enregistre la demande de pose de bombe d'un joueur pour la boucle de jeu. */
public class BombPlaceCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler handler, Server server) {
        // TODO: transmettre à la GameSession pour validation (canPlaceBomb) et création de la bombe
        handler.setPendingBombPlace(true);
    }
}
