package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Server → Clients: broadcast sent once per second while the pre-game countdown is running.
 *
 * <p>When all players in a lobby have set their ready flag, the server starts a countdown
 * (typically 5 seconds) and sends this message every second so that clients can display a
 * visual timer.  When {@code secondsLeft} reaches zero the server initiates the game with
 * a {@link GameInitMessage}.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   byte  secondsLeft — unsigned, number of seconds remaining before the game starts (0-255)
 * </pre>
 * The value is written as a raw byte and read back with {@link DataInputStream#readUnsignedByte()}
 * to avoid sign-extension issues.</p>
 *
 * @see GameInitMessage
 * @see MessageType#COUNTDOWN
 */
public class CountdownMessage extends Message {

    private final int secondsLeft;

    /**
     * Constructs a {@code CountdownMessage}.
     *
     * @param secondsLeft the number of seconds remaining before the game starts; expected in [0, 255]
     */
    public CountdownMessage(int secondsLeft) {
        this.secondsLeft = secondsLeft;
    }

    /**
     * Returns the number of seconds remaining before the game starts.
     * The value is in the range [0, 255].
     *
     * @return seconds remaining
     */
    public int getSecondsLeft() { return secondsLeft; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.COUNTDOWN; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes {@code secondsLeft} as a single raw byte.  Only the lowest 8 bits are
     * transmitted; values above 255 will be silently truncated.</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeByte(secondsLeft);
    }

    /**
     * Reads a {@code CountdownMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static CountdownMessage read(DataInputStream in) throws IOException {
        return new CountdownMessage(in.readUnsignedByte());
    }
}
