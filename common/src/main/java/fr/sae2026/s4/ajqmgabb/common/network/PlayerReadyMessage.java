package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Client → Server: the player signals that they are ready to start the game.
 *
 * <p>Sent when the player clicks the "Ready" button in the lobby waiting room.
 * The server updates the player's ready flag and broadcasts a {@link LobbyUpdateMessage}
 * to all lobby members.  Once every human player in the lobby has sent this message, the
 * server begins the pre-game countdown via {@link CountdownMessage}.</p>
 *
 * <p>Wire format (after the type byte): <em>empty</em>.</p>
 *
 * @see LobbyUpdateMessage
 * @see CountdownMessage
 * @see MessageType#PLAYER_READY
 */
public class PlayerReadyMessage extends Message {

    /**
     * {@inheritDoc}
     *
     * @return {@link MessageType#PLAYER_READY}
     */
    @Override
    public MessageType getType() { return MessageType.PLAYER_READY; }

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
     * Reads a {@code PlayerReadyMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     * Since there is no payload, no bytes are consumed.
     *
     * @param in the input stream (no bytes are read)
     * @return a new {@code PlayerReadyMessage} instance
     * @throws IOException never thrown by this implementation
     */
    static PlayerReadyMessage read(DataInputStream in) throws IOException {
        return new PlayerReadyMessage();
    }
}
