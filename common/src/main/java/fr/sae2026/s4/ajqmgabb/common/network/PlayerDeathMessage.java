package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Server → Client: notifies all clients that a specific player has been eliminated from the game.
 *
 * <p>This message is sent immediately when the server's game logic determines that a player's
 * HP has dropped to zero (e.g. caught in an explosion).  It is distinct from the periodic
 * {@link GameStateMessage} so that clients can trigger a death animation or play a sound effect
 * at the exact tick of death, without waiting for the next state snapshot.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   int  playerId — server-assigned ID of the player who died
 * </pre>
 * </p>
 *
 * @see GameStateMessage.PlayerState#alive()
 * @see MessageType#PLAYER_DEATH
 */
public class PlayerDeathMessage extends Message {

    private final int playerId;

    /**
     * Constructs a {@code PlayerDeathMessage}.
     *
     * @param playerId the server-assigned ID of the player who has been eliminated
     */
    public PlayerDeathMessage(int playerId) {
        this.playerId = playerId;
    }

    /**
     * Returns the server-assigned ID of the player who died.
     *
     * @return the deceased player's ID
     */
    public int getPlayerId() { return playerId; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.PLAYER_DEATH; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes the {@code playerId} as a single int.</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(playerId);
    }

    /**
     * Reads a {@code PlayerDeathMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static PlayerDeathMessage read(DataInputStream in) throws IOException {
        return new PlayerDeathMessage(in.readInt());
    }
}
