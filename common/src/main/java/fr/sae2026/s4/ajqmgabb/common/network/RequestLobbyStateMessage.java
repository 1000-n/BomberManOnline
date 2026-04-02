package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Client → Server: requests a fresh {@link LobbyUpdateMessage} for the lobby the client is currently in.
 *
 * <p>This message is sent by {@code WaitingRoomController} during its initialisation phase.
 * Because the client may re-enter the waiting room after a finished game (where the lobby
 * state has changed), it cannot rely on a previously cached update — it must explicitly ask
 * the server to push the current membership list and ready flags again.</p>
 *
 * <p>On receipt, the server fetches the lobby associated with the sending client and replies
 * with a {@link LobbyUpdateMessage} targeted at that client only.</p>
 *
 * <p>Wire format (after the type byte): <em>empty</em>.</p>
 *
 * @see LobbyUpdateMessage
 * @see MessageType#REQUEST_LOBBY_STATE
 */
public class RequestLobbyStateMessage extends Message {

    /**
     * {@inheritDoc}
     *
     * @return {@link MessageType#REQUEST_LOBBY_STATE}
     */
    @Override
    public MessageType getType() { return MessageType.REQUEST_LOBBY_STATE; }

    /**
     * {@inheritDoc}
     *
     * <p>No bytes are written because this message carries no payload.</p>
     *
     * @param out the output stream (unused)
     * @throws IOException never thrown by this implementation
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        // no payload
    }

    /**
     * Reads a {@code RequestLobbyStateMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     * Since there is no payload, no bytes are consumed.
     *
     * @param in the input stream (no bytes are read)
     * @return a new {@code RequestLobbyStateMessage} instance
     */
    static RequestLobbyStateMessage read(DataInputStream in) {
        return new RequestLobbyStateMessage();
    }
}
