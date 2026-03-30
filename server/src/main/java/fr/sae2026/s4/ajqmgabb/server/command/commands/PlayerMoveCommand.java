package fr.sae2026.s4.ajqmgabb.server.command.commands;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.messages.PlayerMoveMessage;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.Server;
import fr.sae2026.s4.ajqmgabb.server.command.MessageCommand;

/** Enregistre l'intention de déplacement d'un joueur pour traitement dans la boucle de jeu. */
public class PlayerMoveCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler handler, Server server) {
        PlayerMoveMessage msg = (PlayerMoveMessage) message;
        // TODO: transmettre à la GameSession pour validation et application du mouvement
        handler.setPendingMove(msg.direction());
    }
}
