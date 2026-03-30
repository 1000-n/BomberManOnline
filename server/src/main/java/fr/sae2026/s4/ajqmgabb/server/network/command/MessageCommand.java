package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Pattern Commande — chaque type de message entrant est traité
 * par une implémentation dédiée de cette interface.
 */
public interface MessageCommand {
    void execute(Message message, ClientHandler sender);
}