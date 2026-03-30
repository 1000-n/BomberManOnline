package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Serveur → client : initialisation de partie.
 * Contient l'ID local du client, les données de tous les joueurs, et la carte.
 * cells[] est en ordre row-major : index = y * mazeWidth + x.
 * Chaque octet est l'ordinal de CellType.
 */
public class GameInitMessage extends Message {

    public record PlayerInfo(int id, String pseudo, int x, int y, int hp) {}

    private final int         localPlayerId;
    private final PlayerInfo[] players;
    private final int         mazeWidth;
    private final int         mazeHeight;
    private final byte[]      cells;

    public GameInitMessage(int localPlayerId, PlayerInfo[] players,
                           int mazeWidth, int mazeHeight, byte[] cells) {
        this.localPlayerId = localPlayerId;
        this.players       = players;
        this.mazeWidth     = mazeWidth;
        this.mazeHeight    = mazeHeight;
        this.cells         = cells;
    }

    public int          getLocalPlayerId() { return localPlayerId; }
    public PlayerInfo[] getPlayers()       { return players; }
    public int          getMazeWidth()     { return mazeWidth; }
    public int          getMazeHeight()    { return mazeHeight; }
    public byte[]       getCells()         { return cells; }

    @Override
    public MessageType getType() { return MessageType.GAME_INIT; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(localPlayerId);
        out.writeInt(mazeWidth);
        out.writeInt(mazeHeight);
        out.write(cells);
        out.writeInt(players.length);
        for (PlayerInfo p : players) {
            out.writeInt(p.id());
            out.writeUTF(p.pseudo());
            out.writeInt(p.x());
            out.writeInt(p.y());
            out.writeInt(p.hp());
        }
    }

    static GameInitMessage read(DataInputStream in) throws IOException {
        int    localId = in.readInt();
        int    w       = in.readInt();
        int    h       = in.readInt();
        byte[] cells   = new byte[w * h];
        in.readFully(cells);
        int    pCount  = in.readInt();
        PlayerInfo[] players = new PlayerInfo[pCount];
        for (int i = 0; i < pCount; i++) {
            players[i] = new PlayerInfo(
                in.readInt(), in.readUTF(), in.readInt(), in.readInt(), in.readInt()
            );
        }
        return new GameInitMessage(localId, players, w, h, cells);
    }
}
