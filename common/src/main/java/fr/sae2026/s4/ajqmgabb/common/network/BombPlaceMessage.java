package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Client → Server: requests that the server place a bomb at the sending player's current position.
 *
 * <p>This message carries no payload — the server resolves the exact position from the
 * authoritative player state it maintains, preventing position spoofing by malicious clients.
 * The server will silently ignore the request if the player has no bombs remaining or is
 * otherwise ineligible to place one.</p>
 *
 * <p>Wire format (after the type byte): <em>empty</em>.</p>
 *
 * @see BombExplodeMessage
 * @see MessageType#BOMB_PLACE
 */
public class BombPlaceMessage extends Message {

    /**
     * {@inheritDoc}
     *
     * @return {@link MessageType#BOMB_PLACE}
     */
    @Override
    public MessageType getType() { return MessageType.BOMB_PLACE; }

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
     * Reads a {@code BombPlaceMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     * Since there is no payload, no bytes are consumed.
     *
     * @param in the input stream (no bytes are read)
     * @return a new {@code BombPlaceMessage} instance
     * @throws IOException never thrown by this implementation
     */
    static BombPlaceMessage read(DataInputStream in) throws IOException {
        return new BombPlaceMessage();
    }
}
