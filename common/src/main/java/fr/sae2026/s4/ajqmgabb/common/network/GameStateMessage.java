package fr.sae2026.s4.ajqmgabb.common.network;

import fr.sae2026.s4.ajqmgabb.common.model.entity.PowerUpType;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Server → Client: a complete snapshot of the game state, broadcast at approximately 60 FPS.
 *
 * <p>This is the most frequently sent message in the protocol.  At each game-loop tick the server
 * serialises the authoritative state of every moving or transient entity and sends it to all
 * connected clients.  The client uses this snapshot to update its local model and trigger
 * animations — position interpolation (threshold mechanism) is applied client-side to smooth
 * visual movement between ticks.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   int  playerCount
 *   [per player]
 *     int     id
 *     int     x, y, hp
 *     boolean alive
 *     int     availableBombs
 *     boolean speedBoosted
 *     boolean invincible
 *   int  bombCount
 *   [per bomb]
 *     int  id
 *     int  x, y
 *     long fuseRemainingMs
 *   int  powerUpCount
 *   [per power-up]
 *     int  x, y
 *     byte type  (PowerUpType ordinal)
 *   boolean nuclearBombPresent
 *   [if nuclearBombPresent]
 *     int     x, y
 *     boolean activated
 *     long    countdownRemainingMs
 * </pre>
 * </p>
 *
 * <p>The nuclear bomb section is guarded by a presence boolean to keep the common case
 * (no nuclear bomb) as compact as possible.</p>
 *
 * @see GameInitMessage
 * @see MessageType#GAME_STATE
 */
public class GameStateMessage extends Message {

    /**
     * Snapshot of a single player's position and status at a given game tick.
     *
     * @param id             server-assigned player ID
     * @param x              current grid column
     * @param y              current grid row
     * @param hp             current hit points
     * @param alive          {@code false} once the player has been eliminated
     * @param availableBombs number of bombs the player can still place
     * @param speedBoosted   {@code true} while a speed power-up is active
     * @param invincible     {@code true} while an invincibility power-up is active
     */
    public record PlayerState(int id, int x, int y, int hp, boolean alive,
                              int availableBombs, boolean speedBoosted, boolean invincible) {}

    /**
     * Snapshot of an active bomb that has been placed but not yet detonated.
     *
     * @param id              server-assigned bomb ID
     * @param x               grid column where the bomb was placed
     * @param y               grid row where the bomb was placed
     * @param fuseRemainingMs milliseconds until detonation; clients use this for the fuse animation
     */
    public record BombState(int id, int x, int y, long fuseRemainingMs) {}

    /**
     * Snapshot of a power-up item lying on the ground, available for pickup.
     *
     * @param x    grid column of the power-up
     * @param y    grid row of the power-up
     * @param type the kind of bonus this power-up grants when collected
     */
    public record PowerUpState(int x, int y, PowerUpType type) {}

    /**
     * Snapshot of the nuclear bomb — a special, map-wide explosive that is present at most once.
     * Null in the message when no nuclear bomb is present or it has already detonated.
     *
     * @param x                      grid column of the nuclear bomb
     * @param y                      grid row of the nuclear bomb
     * @param activated              {@code true} once a player has triggered the bomb's countdown
     * @param countdownRemainingMs   milliseconds until the nuclear explosion occurs
     */
    public record NuclearBombState(int x, int y, boolean activated, long countdownRemainingMs) {}

    private final PlayerState[]    players;
    private final BombState[]      bombs;
    private final PowerUpState[]   powerUps;
    private final NuclearBombState nuclearBomb; // nullable — absent when no nuclear bomb is active

    /**
     * Constructs a {@code GameStateMessage}.
     *
     * @param players     current state of every player; must not be {@code null}
     * @param bombs       all active (non-detonated) bombs; must not be {@code null}
     * @param powerUps    all uncollected power-ups on the ground; must not be {@code null}
     * @param nuclearBomb the nuclear bomb state, or {@code null} if none is present
     */
    public GameStateMessage(PlayerState[] players, BombState[] bombs,
                            PowerUpState[] powerUps, NuclearBombState nuclearBomb) {
        this.players     = players;
        this.bombs       = bombs;
        this.powerUps    = powerUps;
        this.nuclearBomb = nuclearBomb;
    }

    /**
     * Returns the state of every player in the current tick.
     *
     * @return player state array; never {@code null}
     */
    public PlayerState[]    getPlayers()     { return players; }

    /**
     * Returns the state of every active bomb (placed but not yet exploded) in the current tick.
     *
     * @return bomb state array; never {@code null}, but may be empty
     */
    public BombState[]      getBombs()       { return bombs; }

    /**
     * Returns all power-ups currently lying on the ground and available for pickup.
     *
     * @return power-up state array; never {@code null}, but may be empty
     */
    public PowerUpState[]   getPowerUps()    { return powerUps; }

    /**
     * Returns the state of the nuclear bomb, or {@code null} if it is not present in this game
     * or has already detonated.
     *
     * @return the nuclear bomb state, or {@code null}
     */
    public NuclearBombState getNuclearBomb() { return nuclearBomb; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.GAME_STATE; }

    /**
     * {@inheritDoc}
     *
     * <p>Serialises players, then bombs, then power-ups, then the optional nuclear bomb.
     * Each section is preceded by its element count (int).  The nuclear bomb section is
     * preceded by a boolean presence flag to allow the receiver to skip it entirely
     * when no nuclear bomb is active.</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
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
        // Write a presence flag so the receiver knows whether nuclear bomb data follows
        out.writeBoolean(nuclearBomb != null);
        if (nuclearBomb != null) {
            out.writeInt(nuclearBomb.x());
            out.writeInt(nuclearBomb.y());
            out.writeBoolean(nuclearBomb.activated());
            out.writeLong(nuclearBomb.countdownRemainingMs());
        }
    }

    /**
     * Reads a {@code GameStateMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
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
        // Read the presence flag before attempting to deserialise nuclear bomb fields
        NuclearBombState nuclearBomb = null;
        if (in.readBoolean()) {
            nuclearBomb = new NuclearBombState(
                in.readInt(), in.readInt(), in.readBoolean(), in.readLong()
            );
        }
        return new GameStateMessage(players, bombs, powerUps, nuclearBomb);
    }
}
