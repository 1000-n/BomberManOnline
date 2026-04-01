package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Serveur → client : la bombe nucléaire a explosé.
 * affectedCells contient des paires (x, y) en ordre plat.
 */
public class NuclearExplodeMessage extends Message {

    private final int[] affectedCells;

    public NuclearExplodeMessage(int[] affectedCells) {
        this.affectedCells = affectedCells;
    }

    public int[] getAffectedCells() { return affectedCells; }

    @Override
    public MessageType getType() { return MessageType.NUCLEAR_EXPLODE; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(affectedCells.length);
        for (int v : affectedCells) out.writeInt(v);
    }

    static NuclearExplodeMessage read(DataInputStream in) throws IOException {
        int len = in.readInt();
        int[] cells = new int[len];
        for (int i = 0; i < len; i++) cells[i] = in.readInt();
        return new NuclearExplodeMessage(cells);
    }
}
