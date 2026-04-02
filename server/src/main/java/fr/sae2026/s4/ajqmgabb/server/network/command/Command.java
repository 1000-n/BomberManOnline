package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Base Command interface (Command pattern).
 * Each incoming message type is handled by a dedicated implementation
 * registered in {@link MessageRouter}.
 */
public interface Command {
    /**
     * Executes the command in reaction to an incoming message.
     *
     * @param msg     the received message
     * @param handler the client that sent it
     */
    void execute(Message msg, ClientHandler handler);
}