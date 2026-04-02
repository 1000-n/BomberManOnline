package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Client → Server: the player voluntarily leaves their current lobby.
 *
 * <p>On receipt, the server removes the player from the lobby, updates the player list, and
 * broadcasts a {@link LobbyUpdateMessage} to the remaining participants.  If the departing
 * player was the lobby owner (creator) and other players are still present, the server should
 * promote a new owner or dissolve the lobby entirely, depending on implementation policy.</p>
 *
 * <p>Wire format (after the type byte): <em>empty</em>.</p>
 *
 * @see JoinLobbyMessage
 * @see MessageType#LEAVE_LOBBY
 */
public class LeaveLobbyMessage extends Message {

    /**
     * {@inheritDoc}
     *
     * @return {@link MessageType#LEAVE_LOBBY}
     */
    @Override
    public MessageType getType() { return MessageType.LEAVE_LOBBY; }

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
     * Reads a {@code LeaveLobbyMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     * Since there is no payload, no bytes are consumed.
     *
     * @param in the input stream (no bytes are read)
     * @return a new {@code LeaveLobbyMessage} instance
     * @throws IOException never thrown by this implementation
     */
    static LeaveLobbyMessage read(DataInputStream in) throws IOException {
        return new LeaveLobbyMessage();
    }
}
