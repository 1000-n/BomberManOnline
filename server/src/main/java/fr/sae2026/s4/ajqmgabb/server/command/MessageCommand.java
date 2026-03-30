package fr.sae2026.s4.ajqmgabb.server.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.Server;

/**
 * Interface du pattern <b>Commande</b> pour le routage des messages réseau.
 *
 * <p>Chaque type de message entrant est associé à une commande concrète.
 * Le serveur ne contient aucun if/else sur le type de message — il délègue
 * entièrement à {@link CommandRegistry}.</p>
 *
 * <p>Pour ajouter la gestion d'un nouveau type de message :</p>
 * <ol>
 *   <li>Créer une classe dans le package {@code commands/} qui implémente {@code MessageCommand}.</li>
 *   <li>L'enregistrer dans {@link CommandRegistry}.</li>
 * </ol>
 */
public interface MessageCommand {
    void execute(Message message, ClientHandler handler, Server server);
}
