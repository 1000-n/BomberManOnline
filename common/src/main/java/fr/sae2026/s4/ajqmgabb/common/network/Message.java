package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Abstract base class for every message exchanged over the TCP network protocol.
 *
 * <p>The binary wire format is kept intentionally compact: every message starts with a single
 * unsigned byte holding the {@link MessageType} ordinal, immediately followed by the
 * message-specific payload written by {@link #writeData(DataOutputStream)}.  There is no
 * length prefix — each concrete {@code read(DataInputStream)} implementation is therefore
 * responsible for consuming <em>exactly</em> the bytes its paired {@code writeData} wrote.</p>
 *
 * <p>To send a message, call {@link #send(DataOutputStream)} on any concrete instance.
 * To receive a message, call the static factory {@link #readFrom(DataInputStream)}, which
 * reads the type byte first and then dispatches to the appropriate subclass (Factory pattern).
 * This design keeps all serialisation logic co-located with each message type while providing
 * a single, uniform entry-point for the server's reading loop.</p>
 *
 * <p>Subclasses must be immutable and thread-safe because the same message object may be
 * forwarded to multiple {@link java.io.DataOutputStream} instances when broadcasting.</p>
 *
 * @see MessageType
 * @see #send(DataOutputStream)
 * @see #readFrom(DataInputStream)
 */
public abstract class Message {

    /**
     * Returns the {@link MessageType} constant that identifies this message on the wire.
     * The ordinal of this value is written as the very first byte of every serialised message,
     * allowing the receiver to dispatch to the correct concrete class before reading any payload.
     *
     * @return the type discriminant for this message, never {@code null}
     */
    public abstract MessageType getType();

    /**
     * Writes the message-specific payload bytes to {@code out}.
     *
     * <p>The type byte has <em>already</em> been written by {@link #send(DataOutputStream)}
     * before this method is invoked; implementations must therefore write only their own
     * fields here.  Messages with no payload (e.g. {@link BombPlaceMessage}) leave this
     * method body empty.</p>
     *
     * @param out the output stream wrapping the TCP socket
     * @throws IOException if an I/O error occurs while writing to the stream
     */
    protected abstract void writeData(DataOutputStream out) throws IOException;

    /**
     * Serialises and sends this message over the given output stream.
     *
     * <p>Execution order:
     * <ol>
     *   <li>Write {@link #getType()}.{@link Enum#ordinal() ordinal()} as a single unsigned byte.</li>
     *   <li>Delegate to {@link #writeData(DataOutputStream)} for the payload.</li>
     *   <li>Flush the underlying stream so bytes are actually transmitted to the peer.</li>
     * </ol>
     * The method is declared {@code final} to guarantee that the type byte is always present
     * and that flushing always occurs, regardless of the concrete subclass.</p>
     *
     * @param out the output stream wrapping the TCP socket; must not be {@code null}
     * @throws IOException if an I/O error occurs during writing or flushing
     */
    public final void send(DataOutputStream out) throws IOException {
        out.writeByte(getType().ordinal());
        writeData(out);
        out.flush();
    }

    /**
     * Reads and deserialises the next message from the given input stream.
     *
     * <p>This method blocks until at least one byte is available on the stream.  It reads the
     * type byte first, resolves the corresponding {@link MessageType} constant via its ordinal,
     * then dispatches to the matching concrete {@code read(DataInputStream)} method (Factory
     * pattern).  Each concrete reader consumes exactly the bytes that were written by the paired
     * {@link #writeData(DataOutputStream)} implementation, so the stream is always left in a
     * consistent state ready for the next message.</p>
     *
     * <p>If the type byte does not correspond to any known {@link MessageType} — which typically
     * indicates a TCP connection from a client that is not running Bomberman — an {@link IOException}
     * is thrown and the caller is expected to close the connection.</p>
     *
     * @param in the input stream wrapping the TCP socket; must not be {@code null}
     * @return a fully populated concrete {@link Message} subclass instance, never {@code null}
     * @throws IOException if an I/O error occurs, if the stream closes unexpectedly (EOF),
     *                     or if the type byte does not match any {@link MessageType} constant
     */
    public static Message readFrom(DataInputStream in) throws IOException {
        int typeId = in.readUnsignedByte();
        MessageType[] types = MessageType.values();
        // Guard against unknown type IDs (e.g. connection from an unrelated client)
        if (typeId >= types.length) {
            throw new IOException("Type de message inconnu : " + typeId + " (connexion non-Bomberman ?)");
        }
        MessageType type = types[typeId];
        return switch (type) {
            case CONNECT       -> ConnectMessage.read(in);
            case LOBBY_LIST    -> LobbyListMessage.read(in);
            case JOIN_LOBBY    -> JoinLobbyMessage.read(in);
            case LEAVE_LOBBY   -> LeaveLobbyMessage.read(in);
            case LOBBY_UPDATE  -> LobbyUpdateMessage.read(in);
            case PLAYER_READY  -> PlayerReadyMessage.read(in);
            case CHAT_MESSAGE  -> ChatMessage.read(in);
            case GAME_INIT     -> GameInitMessage.read(in);
            case GAME_INIT_ACK -> GameInitAckMessage.read(in);
            case PLAYER_MOVE   -> PlayerMoveMessage.read(in);
            case BOMB_PLACE    -> BombPlaceMessage.read(in);
            case BOMB_EXPLODE  -> BombExplodeMessage.read(in);
            case PLAYER_DEATH  -> PlayerDeathMessage.read(in);
            case GAME_STATE    -> GameStateMessage.read(in);
            case GAME_OVER     -> GameOverMessage.read(in);
            case COUNTDOWN            -> CountdownMessage.read(in);
            case REQUEST_LOBBY_STATE  -> RequestLobbyStateMessage.read(in);
            case NUCLEAR_EXPLODE      -> NuclearExplodeMessage.read(in);
        };
    }
}
