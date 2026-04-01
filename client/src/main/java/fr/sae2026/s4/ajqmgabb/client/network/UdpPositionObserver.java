package fr.sae2026.s4.ajqmgabb.client.network;

import fr.sae2026.s4.ajqmgabb.common.network.udp.UdpPositionPacket;

/**
 * Observateur UDP (extension du pattern Observateur de NetworkManager).
 *
 * Appelé sur le thread JavaFX à chaque paquet de positions reçu via UDP,
 * uniquement si le numéro de frame est plus récent que le dernier traité.
 */
public interface UdpPositionObserver {
    void onUdpPositions(long frameNumber, UdpPositionPacket.PlayerPos[] positions);
}
