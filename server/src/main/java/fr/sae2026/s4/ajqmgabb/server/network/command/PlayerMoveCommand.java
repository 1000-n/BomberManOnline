package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.PlayerMoveMessage;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Commande PLAYER_MOVE : à brancher sur la boucle de jeu serveur.
 * TODO : appliquer le mouvement à l'état serveur quand la boucle de jeu est implémentée.
 */
public class PlayerMoveCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        PlayerMoveMessage msg = (PlayerMoveMessage) message;
        Logger.getInstance().info(sender.getPseudo() + " → " + msg.getDirection());
        // TODO : déléguer à la session de jeu du salon
    }
}
