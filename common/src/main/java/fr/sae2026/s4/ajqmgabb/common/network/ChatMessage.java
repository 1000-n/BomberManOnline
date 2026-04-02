package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Bidirectional: a chat message sent either in a lobby waiting room or during an active game.
 *
 * <p>When sent by a <em>client</em>, the server broadcasts a copy to all other participants
 * in the same lobby or game session.  The server may also originate chat messages itself
 * (e.g. system announcements), in which case {@code senderPseudo} is conventionally set to
 * a reserved name such as {@code "SERVER"}.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   UTF  senderPseudo — display name of the message author (Java Modified UTF-8)
 *   UTF  content      — the chat message body (Java Modified UTF-8)
 * </pre>
 * Both fields use {@link DataOutputStream#writeUTF} / {@link DataInputStream#readUTF}, which
 * prefix each string with a 2-byte length, limiting individual strings to 65 535 bytes.</p>
 *
 * @see MessageType#CHAT_MESSAGE
 */
public class ChatMessage extends Message {

    private final String senderPseudo;
    private final String content;

    /**
     * Constructs a {@code ChatMessage}.
     *
     * @param senderPseudo the display name of the player who wrote the message; must not be {@code null}
     * @param content      the body of the chat message; must not be {@code null}
     */
    public ChatMessage(String senderPseudo, String content) {
        this.senderPseudo = senderPseudo;
        this.content      = content;
    }

    /**
     * Returns the display name of the player (or system entity) who sent the message.
     *
     * @return the sender's pseudo, never {@code null}
     */
    public String getSenderPseudo() { return senderPseudo; }

    /**
     * Returns the body of the chat message.
     *
     * @return the message content, never {@code null}
     */
    public String getContent()      { return content; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.CHAT_MESSAGE; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes {@code senderPseudo} then {@code content} as Java Modified UTF-8 strings
     * using {@link DataOutputStream#writeUTF}.</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(senderPseudo);
        out.writeUTF(content);
    }

    /**
     * Reads a {@code ChatMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static ChatMessage read(DataInputStream in) throws IOException {
        return new ChatMessage(in.readUTF(), in.readUTF());
    }
}
