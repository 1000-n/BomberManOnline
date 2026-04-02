package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Client → Server: acknowledgement that the {@link GameInitMessage} was successfully received and processed.
 *
 * <p>After sending {@link GameInitMessage}, the server waits for an ACK from every client before
 * starting the game loop.  This handshake ensures that all players have the complete initial game
 * state (maze layout, spawn positions, etc.) before any game tick is broadcast.  Clients that fail
 * to ACK within a configurable timeout are disconnected.</p>
 *
 * <p>Wire format (after the type byte): <em>empty</em>.</p>
 *
 * @see GameInitMessage
 * @see MessageType#GAME_INIT_ACK
 */
public class GameInitAckMessage extends Message {

    /**
     * {@inheritDoc}
     *
     * @return {@link MessageType#GAME_INIT_ACK}
     */
    @Override
    public MessageType getType() { return MessageType.GAME_INIT_ACK; }

    /**
     * {@inheritDoc}
     *
     * <p>No bytes are written because this message carries no payload.</p>
     *
     * @param out the output stream (unused)
     * @throws IOException never thrown by this implementation
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {}

    /**
     * Reads a {@code GameInitAckMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     * Since there is no payload, no bytes are consumed.
     *
     * @param in the input stream (no bytes are read)
     * @return a new {@code GameInitAckMessage} instance
     * @throws IOException never thrown by this implementation
     */
    static GameInitAckMessage read(DataInputStream in) throws IOException {
        return new GameInitAckMessage();
    }
}
