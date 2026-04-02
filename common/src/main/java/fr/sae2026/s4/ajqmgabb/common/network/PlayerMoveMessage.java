package fr.sae2026.s4.ajqmgabb.common.network;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Client → Server: reports a directional movement input from the player.
 *
 * <p>This message is sent every time the player presses or holds a movement key.
 * The server applies the movement to the authoritative player position, validates it
 * against the maze walls, and reflects the result in the next {@link GameStateMessage}
 * broadcast.  Because player positions during a live game are transmitted over UDP
 * (see {@link fr.sae2026.s4.ajqmgabb.common.network.udp.UdpPositionPacket}), this TCP
 * message is used only as a fallback or for initial input delivery.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   byte  direction — unsigned ordinal of the {@link Direction} enum constant
 * </pre>
 * The value is written with {@link DataOutputStream#writeByte} and read back with
 * {@link DataInputStream#readUnsignedByte()} to avoid sign-extension issues.</p>
 *
 * @see Direction
 * @see MessageType#PLAYER_MOVE
 */
public class PlayerMoveMessage extends Message {

    private final Direction direction;

    /**
     * Constructs a {@code PlayerMoveMessage}.
     *
     * @param direction the direction in which the player wants to move; must not be {@code null}
     */
    public PlayerMoveMessage(Direction direction) {
        this.direction = direction;
    }

    /**
     * Returns the direction of the movement input.
     *
     * @return the movement direction; never {@code null}
     */
    public Direction getDirection() { return direction; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.PLAYER_MOVE; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes the {@link Direction} ordinal as a single unsigned byte.</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeByte(direction.ordinal());
    }

    /**
     * Reads a {@code PlayerMoveMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static PlayerMoveMessage read(DataInputStream in) throws IOException {
        return new PlayerMoveMessage(Direction.values()[in.readUnsignedByte()]);
    }
}
