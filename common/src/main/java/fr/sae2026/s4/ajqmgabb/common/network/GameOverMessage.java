package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Serveur → client : fin de partie. winnerId = -1 si match nul. */
public class GameOverMessage extends Message {

    private final int    winnerId;
    private final String winnerPseudo;

    public GameOverMessage(int winnerId, String winnerPseudo) {
        this.winnerId     = winnerId;
        this.winnerPseudo = winnerPseudo != null ? winnerPseudo : "";
    }

    public int    getWinnerId()     { return winnerId; }
    public String getWinnerPseudo() { return winnerPseudo; }

    @Override
    public MessageType getType() { return MessageType.GAME_OVER; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(winnerId);
        out.writeUTF(winnerPseudo);
    }

    static GameOverMessage read(DataInputStream in) throws IOException {
        return new GameOverMessage(in.readInt(), in.readUTF());
    }
}