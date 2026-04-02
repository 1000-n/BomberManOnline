package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Command pattern interface for server-side message handling.
 * <p>
 * Each incoming {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType} has exactly
 * one {@code MessageCommand} implementation registered in {@link MessageRouter}.
 * This eliminates long {@code if/else} or {@code switch} chains in the I/O loop and
 * makes it trivial to add new message types without modifying existing code.
 */
public interface MessageCommand {
    /**
     * Handles an incoming message from a client.
     *
     * @param message the decoded message (cast to the appropriate subtype inside the implementation)
     * @param sender  the {@link ClientHandler} that received the message
     */
    void execute(Message message, ClientHandler sender);
}