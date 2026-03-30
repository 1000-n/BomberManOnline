package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Serveur → client : état courant d'un salon (liste joueurs + prêt). */
public class LobbyUpdateMessage extends Message {

    private final String    lobbyId;
    private final String[]  playerPseudos;
    private final boolean[] readyFlags;
    private final int       maxPlayers;

    public LobbyUpdateMessage(String lobbyId, String[] playerPseudos,
                              boolean[] readyFlags, int maxPlayers) {
        this.lobbyId       = lobbyId;
        this.playerPseudos = playerPseudos;
        this.readyFlags    = readyFlags;
        this.maxPlayers    = maxPlayers;
    }

    public String    getLobbyId()        { return lobbyId; }
    public String[]  getPlayerPseudos()  { return playerPseudos; }
    public boolean[] getReadyFlags()     { return readyFlags; }
    public int       getMaxPlayers()     { return maxPlayers; }

    @Override
    public MessageType getType() { return MessageType.LOBBY_UPDATE; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(lobbyId);
        out.writeInt(maxPlayers);
        out.writeInt(playerPseudos.length);
        for (int i = 0; i < playerPseudos.length; i++) {
            out.writeUTF(playerPseudos[i]);
            out.writeBoolean(readyFlags[i]);
        }
    }

    static LobbyUpdateMessage read(DataInputStream in) throws IOException {
        String  id    = in.readUTF();
        int     max   = in.readInt();
        int     count = in.readInt();
        String[]  pseudos = new String[count];
        boolean[] ready   = new boolean[count];
        for (int i = 0; i < count; i++) {
            pseudos[i] = in.readUTF();
            ready[i]   = in.readBoolean();
        }
        return new LobbyUpdateMessage(id, pseudos, ready, max);
    }
}