package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Serveur → client : snapshot de l'état de jeu (broadcast ~60 FPS).
 * Contient la position et l'état de tous les joueurs et bombes actives.
 */
public class GameStateMessage extends Message {

    public record PlayerState(int id, int x, int y, int hp, boolean alive, int availableBombs) {}
    public record BombState(int id, int x, int y, long fuseRemainingMs) {}

    private final PlayerState[] players;
    private final BombState[]   bombs;

    public GameStateMessage(PlayerState[] players, BombState[] bombs) {
        this.players = players;
        this.bombs   = bombs;
    }

    public PlayerState[] getPlayers() { return players; }
    public BombState[]   getBombs()   { return bombs; }

    @Override
    public MessageType getType() { return MessageType.GAME_STATE; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(players.length);
        for (PlayerState p : players) {
            out.writeInt(p.id());
            out.writeInt(p.x());
            out.writeInt(p.y());
            out.writeInt(p.hp());
            out.writeBoolean(p.alive());
            out.writeInt(p.availableBombs());
        }
        out.writeInt(bombs.length);
        for (BombState b : bombs) {
            out.writeInt(b.id());
            out.writeInt(b.x());
            out.writeInt(b.y());
            out.writeLong(b.fuseRemainingMs());
        }
    }

    static GameStateMessage read(DataInputStream in) throws IOException {
        int pCount = in.readInt();
        PlayerState[] players = new PlayerState[pCount];
        for (int i = 0; i < pCount; i++) {
            players[i] = new PlayerState(
                in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readBoolean(), in.readInt()
            );
        }
        int bCount = in.readInt();
        BombState[] bombs = new BombState[bCount];
        for (int i = 0; i < bCount; i++) {
            bombs[i] = new BombState(in.readInt(), in.readInt(), in.readInt(), in.readLong());
        }
        return new GameStateMessage(players, bombs);
    }
}