package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Serveur → client : une bombe a explosé.
 * affectedCells contient des paires (x, y) en ordre plat.
 */
public class BombExplodeMessage extends Message {

    private final int   bombId;
    private final int[] affectedCells; // [x0, y0, x1, y1, ...]

    public BombExplodeMessage(int bombId, int[] affectedCells) {
        this.bombId        = bombId;
        this.affectedCells = affectedCells;
    }

    public int   getBombId()          { return bombId; }
    public int[] getAffectedCells()   { return affectedCells; }

    @Override
    public MessageType getType() { return MessageType.BOMB_EXPLODE; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(bombId);
        out.writeInt(affectedCells.length);
        for (int v : affectedCells) out.writeInt(v);
    }

    static BombExplodeMessage read(DataInputStream in) throws IOException {
        int   id  = in.readInt();
        int   len = in.readInt();
        int[] cells = new int[len];
        for (int i = 0; i < len; i++) cells[i] = in.readInt();
        return new BombExplodeMessage(id, cells);
    }
}
