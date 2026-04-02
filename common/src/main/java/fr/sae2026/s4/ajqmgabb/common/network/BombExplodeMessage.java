package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Server → Client: notifies the client that a specific bomb has exploded and which cells were hit.
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   int  bombId          — unique identifier of the detonated bomb
 *   int  length          — number of ints in the affectedCells array (must be even)
 *   int  affectedCells[] — flat list of (x, y) coordinate pairs: [x0, y0, x1, y1, …]
 * </pre>
 * The affected cells define the blast area and are used by the client both to trigger explosion
 * animations and to destroy any destructible walls within the radius.</p>
 *
 * @see BombPlaceMessage
 * @see MessageType#BOMB_EXPLODE
 */
public class BombExplodeMessage extends Message {

    private final int   bombId;
    private final int[] affectedCells; // flat array of coordinate pairs: [x0, y0, x1, y1, ...]

    /**
     * Constructs a {@code BombExplodeMessage}.
     *
     * @param bombId        the unique ID of the bomb that exploded
     * @param affectedCells flat array of (x, y) coordinate pairs describing every cell hit by the
     *                      blast; the length of this array must therefore be even
     */
    public BombExplodeMessage(int bombId, int[] affectedCells) {
        this.bombId        = bombId;
        this.affectedCells = affectedCells;
    }

    /**
     * Returns the unique identifier of the bomb that exploded.
     * This ID matches the one assigned by the server when the bomb was placed.
     *
     * @return the bomb ID
     */
    public int   getBombId()          { return bombId; }

    /**
     * Returns the flat array of grid coordinates affected by the explosion.
     * Pairs are laid out as {@code [x0, y0, x1, y1, …]}, so the total number of
     * distinct affected cells is {@code affectedCells.length / 2}.
     *
     * @return the affected cell coordinates; never {@code null}, but may be empty
     */
    public int[] getAffectedCells()   { return affectedCells; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.BOMB_EXPLODE; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes {@code bombId} (int), {@code affectedCells.length} (int),
     * then each element of {@code affectedCells} as an int.</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(bombId);
        out.writeInt(affectedCells.length);
        for (int v : affectedCells) out.writeInt(v);
    }

    /**
     * Reads a {@code BombExplodeMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static BombExplodeMessage read(DataInputStream in) throws IOException {
        int   id  = in.readInt();
        int   len = in.readInt();
        int[] cells = new int[len];
        for (int i = 0; i < len; i++) cells[i] = in.readInt();
        return new BombExplodeMessage(id, cells);
    }
}
