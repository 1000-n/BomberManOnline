package fr.sae2026.s4.ajqmgabb.common.network;

import fr.sae2026.s4.ajqmgabb.common.model.entity.PowerUpType;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Serveur → client : snapshot de l'état de jeu (broadcast ~60 FPS).
 * Contient la position et l'état de tous les joueurs et bombes actives.
 */
public class GameStateMessage extends Message {

    public record PlayerState(int id, int x, int y, int hp, boolean alive,
                              int availableBombs, boolean speedBoosted, boolean invincible) {}
    public record BombState(int id, int x, int y, long fuseRemainingMs) {}
    public record PowerUpState(int x, int y, PowerUpType type) {}
    /** Null dans le message si la bombe nucléaire n'est pas présente ou déjà explosée. */
    public record NuclearBombState(int x, int y, boolean activated, long countdownRemainingMs) {}

    private final PlayerState[]    players;
    private final BombState[]      bombs;
    private final PowerUpState[]   powerUps;
    private final NuclearBombState nuclearBomb; // nullable

    public GameStateMessage(PlayerState[] players, BombState[] bombs,
                            PowerUpState[] powerUps, NuclearBombState nuclearBomb) {
        this.players     = players;
        this.bombs       = bombs;
        this.powerUps    = powerUps;
        this.nuclearBomb = nuclearBomb;
    }

    public PlayerState[]    getPlayers()     { return players; }
    public BombState[]      getBombs()       { return bombs; }
    public PowerUpState[]   getPowerUps()    { return powerUps; }
    public NuclearBombState getNuclearBomb() { return nuclearBomb; }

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
            out.writeBoolean(p.speedBoosted());
            out.writeBoolean(p.invincible());
        }
        out.writeInt(bombs.length);
        for (BombState b : bombs) {
            out.writeInt(b.id());
            out.writeInt(b.x());
            out.writeInt(b.y());
            out.writeLong(b.fuseRemainingMs());
        }
        out.writeInt(powerUps.length);
        for (PowerUpState pu : powerUps) {
            out.writeInt(pu.x());
            out.writeInt(pu.y());
            out.writeByte(pu.type().ordinal());
        }
        out.writeBoolean(nuclearBomb != null);
        if (nuclearBomb != null) {
            out.writeInt(nuclearBomb.x());
            out.writeInt(nuclearBomb.y());
            out.writeBoolean(nuclearBomb.activated());
            out.writeLong(nuclearBomb.countdownRemainingMs());
        }
    }

    static GameStateMessage read(DataInputStream in) throws IOException {
        int pCount = in.readInt();
        PlayerState[] players = new PlayerState[pCount];
        for (int i = 0; i < pCount; i++) {
            players[i] = new PlayerState(
                in.readInt(), in.readInt(), in.readInt(), in.readInt(),
                in.readBoolean(), in.readInt(), in.readBoolean(), in.readBoolean()
            );
        }
        int bCount = in.readInt();
        BombState[] bombs = new BombState[bCount];
        for (int i = 0; i < bCount; i++) {
            bombs[i] = new BombState(in.readInt(), in.readInt(), in.readInt(), in.readLong());
        }
        int puCount = in.readInt();
        PowerUpState[] powerUps = new PowerUpState[puCount];
        for (int i = 0; i < puCount; i++) {
            powerUps[i] = new PowerUpState(
                in.readInt(), in.readInt(), PowerUpType.values()[in.readByte()]
            );
        }
        NuclearBombState nuclearBomb = null;
        if (in.readBoolean()) {
            nuclearBomb = new NuclearBombState(
                in.readInt(), in.readInt(), in.readBoolean(), in.readLong()
            );
        }
        return new GameStateMessage(players, bombs, powerUps, nuclearBomb);
    }
}