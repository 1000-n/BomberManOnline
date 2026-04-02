package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Server → Client: notifies all clients that the nuclear bomb has detonated and which cells were destroyed.
 *
 * <p>Unlike a standard {@link BombExplodeMessage}, a nuclear explosion typically covers a
 * much larger area and may destroy indestructible walls or trigger a special end-game sequence.
 * The server sends this message once, immediately after the nuclear bomb's countdown reaches zero.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   int  length          — number of ints in the affectedCells array (must be even)
 *   int  affectedCells[] — flat list of (x, y) coordinate pairs: [x0, y0, x1, y1, …]
 * </pre>
 * Note that — unlike {@link BombExplodeMessage} — there is no bomb ID, because only one
 * nuclear bomb can exist per game session.</p>
 *
 * @see BombExplodeMessage
 * @see GameStateMessage.NuclearBombState
 * @see MessageType#NUCLEAR_EXPLODE
 */
public class NuclearExplodeMessage extends Message {

    private final int[] affectedCells;

    /**
     * Constructs a {@code NuclearExplodeMessage}.
     *
     * @param affectedCells flat array of (x, y) coordinate pairs describing every cell destroyed
     *                      by the nuclear explosion; length must be even
     */
    public NuclearExplodeMessage(int[] affectedCells) {
        this.affectedCells = affectedCells;
    }

    /**
     * Returns the flat array of grid coordinates affected by the nuclear explosion.
     * Pairs are laid out as {@code [x0, y0, x1, y1, …]}, so the number of
     * distinct affected cells is {@code affectedCells.length / 2}.
     *
     * @return the affected cell coordinates; never {@code null}, but may be empty
     */
    public int[] getAffectedCells() { return affectedCells; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.NUCLEAR_EXPLODE; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes {@code affectedCells.length} (int), then each coordinate value as an int.</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(affectedCells.length);
        for (int v : affectedCells) out.writeInt(v);
    }

    /**
     * Reads a {@code NuclearExplodeMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static NuclearExplodeMessage read(DataInputStream in) throws IOException {
        int len = in.readInt();
        int[] cells = new int[len];
        for (int i = 0; i < len; i++) cells[i] = in.readInt();
        return new NuclearExplodeMessage(cells);
    }
}
