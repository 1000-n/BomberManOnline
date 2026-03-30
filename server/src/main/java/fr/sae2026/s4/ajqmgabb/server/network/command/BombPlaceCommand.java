package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Commande BOMB_PLACE : à brancher sur la boucle de jeu serveur.
 * TODO : appliquer la pose de bombe à l'état serveur quand la boucle de jeu est implémentée.
 */
public class BombPlaceCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        Logger.getInstance().info(sender.getPseudo() + " pose une bombe");
        // TODO : déléguer à la session de jeu du salon
    }
}