package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Client → Server: initial handshake message sent by the client right after opening the TCP connection.
 *
 * <p>This is always the very first message on a new socket.  The server reads the pseudo and
 * registers it with the new {@code ClientHandler}.  If the server rejects the pseudo (e.g. it
 * is already taken or invalid), it should close the connection immediately.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   UTF  pseudo — the player's chosen display name (Java Modified UTF-8)
 * </pre>
 * The string is written with {@link DataOutputStream#writeUTF}, which limits it to 65 535 bytes.</p>
 *
 * @see MessageType#CONNECT
 */
public class ConnectMessage extends Message {

    private final String pseudo;

    /**
     * Constructs a {@code ConnectMessage}.
     *
     * @param pseudo the player's chosen display name; must not be {@code null} or blank
     */
    public ConnectMessage(String pseudo) {
        this.pseudo = pseudo;
    }

    /**
     * Returns the player's chosen display name as provided at connection time.
     *
     * @return the pseudo, never {@code null}
     */
    public String getPseudo() { return pseudo; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.CONNECT; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes the player pseudo as a Java Modified UTF-8 string
     * using {@link DataOutputStream#writeUTF}.</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(pseudo);
    }

    /**
     * Reads a {@code ConnectMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static ConnectMessage read(DataInputStream in) throws IOException {
        return new ConnectMessage(in.readUTF());
    }
}
