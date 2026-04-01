package fr.sae2026.s4.ajqmgabb.common.network.udp;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

import java.nio.ByteBuffer;
import java.util.List;

/**
 * Paquet UDP de mise à jour des positions joueurs.
 *
 * Format binaire (sans type tag — port UDP dédié) :
 *   [long  frameNumber  (8)]
 *   [byte  playerCount  (1)]
 *   [int   id, int x, int y (12)] × N
 *
 * Total : 9 + 12×N octets (57 octets pour 4 joueurs).
 *
 * Enregistrement client → serveur :
 *   [int clientId (4)] — envoyé une seule fois à l'init,
 *   permet au serveur d'apprendre l'adresse UDP du client.
 */
public class UdpPositionPacket {

    public record PlayerPos(int id, int x, int y) {}

    private final long        frameNumber;
    private final PlayerPos[] positions;

    public UdpPositionPacket(long frameNumber, PlayerPos[] positions) {
        this.frameNumber = frameNumber;
        this.positions   = positions;
    }

    public long        frameNumber() { return frameNumber; }
    public PlayerPos[] positions()   { return positions;   }

    // -----------------------------------------------------------------------
    // Sérialisation
    // -----------------------------------------------------------------------

    /** Sérialise un snapshot de positions pour diffusion serveur → client. */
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

    /** Désérialise un datagramme reçu côté client. */
    public static UdpPositionPacket deserialize(byte[] data, int length) {
        ByteBuffer buf   = ByteBuffer.wrap(data, 0, length);
        long  frame      = buf.getLong();
        int   count      = buf.get() & 0xFF;
        PlayerPos[] pos  = new PlayerPos[count];
        for (int i = 0; i < count; i++) {
            pos[i] = new PlayerPos(buf.getInt(), buf.getInt(), buf.getInt());
        }
        return new UdpPositionPacket(frame, pos);
    }

    // -----------------------------------------------------------------------
    // Paquet d'enregistrement client → serveur
    // -----------------------------------------------------------------------

    /** Sérialise un paquet d'enregistrement (clientId seul). */
    public static byte[] serializeRegistration(int clientId) {
        return ByteBuffer.allocate(4).putInt(clientId).array();
    }

    /** Désérialise un paquet d'enregistrement reçu côté serveur. */
    public static int deserializeRegistration(byte[] data) {
        return ByteBuffer.wrap(data).getInt();
    }
}
