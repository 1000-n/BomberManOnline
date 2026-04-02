package fr.sae2026.s4.ajqmgabb.common.dto;

import java.io.Serializable;

/**
 * Base interface for all messages exchanged between the client and the server over the network.
 * <p>
 * Every concrete message must implement this interface to be serializable and identifiable
 * by its type, allowing the receiver to dispatch it to the appropriate handler.
 * </p>
 */
public interface NetworkMessage extends Serializable {

    /**
     * Returns the type identifier of this network message.
     * <p>
     * This identifier is used by both the client and the server to determine
     * the nature of the message and route it to the correct handler.
     * </p>
     *
     * @return an integer representing the message type
     */
    int getType();
}