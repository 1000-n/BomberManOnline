package fr.sae2026.s4.ajqmgabb.common.network.udp;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

import java.nio.ByteBuffer;
import java.util.List;

/**
 * UDP datagram carrying real-time player position updates from the server to all clients.
 *
 * <p>Position data is sent over UDP (rather than TCP) because <em>freshness matters more than
 * reliability</em>: a dropped or late packet is simply ignored in favour of the next one.
 * This avoids the head-of-line blocking that TCP retransmissions would introduce at 60 FPS.</p>
 *
 * <p>There is no type byte in these datagrams — the dedicated UDP port makes message-type
 * discrimination unnecessary.  The {@code frameNumber} field is used by the client to discard
 * out-of-order packets: if a received packet's frame number is less than or equal to the last
 * processed frame number, the packet is silently dropped.</p>
 *
 * <p><strong>Position snapshot wire format</strong> (server → client, {@code 9 + 12×N} bytes):
 * <pre>
 *   long  frameNumber   (8 bytes) — monotonically increasing game-loop tick counter
 *   byte  playerCount   (1 byte)  — number of player entries following (unsigned, 0-255)
 *   [per player, 12 bytes each]
 *     int  id           (4 bytes) — server-assigned player ID
 *     int  x            (4 bytes) — current grid column
 *     int  y            (4 bytes) — current grid row
 * </pre>
 * Example: 57 bytes for 4 players.</p>
 *
 * <p><strong>Registration packet wire format</strong> (client → server, 4 bytes):
 * <pre>
 *   int  clientId       (4 bytes) — the client's own player ID
 * </pre>
 * This one-time packet is sent by the client at game start so the server can record the
 * client's UDP source address and port, enabling it to send subsequent position snapshots
 * to the correct destination.</p>
 *
 * @see fr.sae2026.s4.ajqmgabb.common.network.GameStateMessage
 */
public class UdpPositionPacket {

    /**
     * A single player's position at a given game tick.
     *
     * @param id server-assigned player ID
     * @param x  current grid column
     * @param y  current grid row
     */
    public record PlayerPos(int id, int x, int y) {}

    private final long        frameNumber;
    private final PlayerPos[] positions;

    /**
     * Constructs a {@code UdpPositionPacket} from already-parsed data.
     * Typically created by {@link #deserialize(byte[], int)} on the client side.
     *
     * @param frameNumber monotonically increasing game-loop tick counter
     * @param positions   array of player positions included in this snapshot; must not be {@code null}
     */
    public UdpPositionPacket(long frameNumber, PlayerPos[] positions) {
        this.frameNumber = frameNumber;
        this.positions   = positions;
    }

    /**
     * Returns the game-loop tick counter for this snapshot.
     * Clients use this to discard out-of-order datagrams: a packet is ignored if its
     * frame number is less than or equal to the last processed frame number.
     *
     * @return the frame number
     */
    public long        frameNumber() { return frameNumber; }

    /**
     * Returns the array of player positions carried by this packet.
     *
     * @return position array; never {@code null}
     */
    public PlayerPos[] positions()   { return positions;   }

    // -----------------------------------------------------------------------
    // Serialisation
    // -----------------------------------------------------------------------

    /**
     * Serialises a position snapshot for server → client broadcast.
     *
     * <p>Allocates a byte array of exactly {@code 9 + 12 × players.size()} bytes and fills
     * it with the frame number, the player count, and one (id, x, y) triple per player.</p>
     *
     * @param frameNumber the current game-loop tick counter
     * @param players     the list of all active players whose positions should be included;
     *                    must not be {@code null}
     * @return a newly allocated byte array ready to be sent as a UDP datagram
     */
    public static byte[] serialize(long frameNumber, List<Player> players) {
        ByteBuffer buf = ByteBuffer.allocate(9 + 12 * players.size());
        buf.putLong(frameNumber);
        buf.put((byte) players.size());
        for (Player p : players) {
            buf.putInt(p.getId());
            buf.putInt(p.getX());
            buf.putInt(p.getY());
        }
        return buf.array();
    }

    /**
     * Deserialises a position-snapshot datagram received on the client side.
     *
     * <p>Only the first {@code length} bytes of {@code data} are read; the rest are ignored.
     * If the datagram is truncated or malformed, the behaviour is undefined (a
     * {@link java.nio.BufferUnderflowException} will be thrown by the underlying
     * {@link ByteBuffer}).</p>
     *
     * @param data   the raw datagram bytes as received from the socket
     * @param length the number of valid bytes in {@code data} (i.e. the datagram length)
     * @return the deserialised position snapshot
     */
    public static UdpPositionPacket deserialize(byte[] data, int length) {
        ByteBuffer buf   = ByteBuffer.wrap(data, 0, length);
        long  frame      = buf.getLong();
        int   count      = buf.get() & 0xFF; // mask to treat the byte as unsigned (0-255)
        PlayerPos[] pos  = new PlayerPos[count];
        for (int i = 0; i < count; i++) {
            pos[i] = new PlayerPos(buf.getInt(), buf.getInt(), buf.getInt());
        }
        return new UdpPositionPacket(frame, pos);
    }

    // -----------------------------------------------------------------------
    // Registration packet (client → server)
    // -----------------------------------------------------------------------

    /**
     * Serialises a registration packet containing only the client's player ID.
     *
     * <p>The client sends this packet once, immediately after the game starts, so that the
     * server can learn the client's UDP source address and begin sending position snapshots
     * to it.  The packet is just 4 bytes: the {@code clientId} as a big-endian int.</p>
     *
     * @param clientId the server-assigned ID of the connecting player
     * @return a 4-byte array containing the serialised client ID
     */
    public static byte[] serializeRegistration(int clientId) {
        return ByteBuffer.allocate(4).putInt(clientId).array();
    }

    /**
     * Deserialises a registration packet received on the server side.
     *
     * <p>Reads the first 4 bytes of {@code data} as a big-endian int and returns the
     * client ID.  The server then associates the datagram's source address with this ID
     * for future position broadcasts.</p>
     *
     * @param data the raw datagram bytes; must be at least 4 bytes long
     * @return the client's player ID extracted from the packet
     */
    public static int deserializeRegistration(byte[] data) {
        return ByteBuffer.wrap(data).getInt();
    }
}
