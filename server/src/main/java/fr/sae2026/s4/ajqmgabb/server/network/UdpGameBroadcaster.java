package fr.sae2026.s4.ajqmgabb.server.network;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.network.udp.UdpPositionPacket;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Diffuseur UDP des positions joueurs (serveur → clients).
 *
 * Cycle de vie :
 *  1. {@link #start()} — ouvre le socket UDP et lance le thread d'enregistrement.
 *  2. À chaque tick de jeu, {@link #broadcast} envoie un datagramme compact à
 *     chaque client enregistré.
 *  3. {@link #stop()} — ferme le socket ; le thread d'enregistrement se termine.
 *
 * Enregistrement (client → serveur) :
 *  Le client envoie un datagramme de 4 octets {clientId} quand la partie démarre.
 *  Ce thread reçoit ces paquets et stocke l'adresse de chaque client.
 */
public class UdpGameBroadcaster {

    private final int                                     udpPort;
    private DatagramSocket                                socket;
    private final ConcurrentHashMap<Integer, InetSocketAddress> clientAddresses
            = new ConcurrentHashMap<>();

    public UdpGameBroadcaster(int udpPort) {
        this.udpPort = udpPort;
    }

    // -----------------------------------------------------------------------
    // Cycle de vie
    // -----------------------------------------------------------------------

    /**
     * Opens the UDP socket and starts the registration listener thread.
     * If the socket cannot be opened (port in use, permission denied, etc.)
     * the error is logged and broadcasting is silently disabled for this session.
     */
    public void start() {
        try {
            socket = new DatagramSocket(udpPort);
            Logger.getInstance().info("UDP broadcaster démarré sur le port " + udpPort);
        } catch (IOException e) {
            Logger.getInstance().error("Impossible d'ouvrir le socket UDP : " + e.getMessage());
            return;
        }

        // Daemon thread: automatically terminated when the JVM shuts down
        Thread t = new Thread(this::listenForRegistrations, "udp-registrar");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Closes the UDP socket, which also unblocks the {@link #listenForRegistrations()} loop.
     */
    public void stop() {
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }

    // -----------------------------------------------------------------------
    // Diffusion
    // -----------------------------------------------------------------------

    /**
     * Envoie un datagramme de positions à chaque client enregistré.
     * Appelé depuis le thread de jeu (~60 fois/s) — non bloquant.
     */
    public void broadcast(long frameNumber, List<Player> players) {
        if (socket == null || socket.isClosed() || clientAddresses.isEmpty()) return;
        byte[] data = UdpPositionPacket.serialize(frameNumber, players);
        for (InetSocketAddress addr : clientAddresses.values()) {
            try {
                socket.send(new DatagramPacket(data, data.length, addr));
            } catch (IOException e) {
                Logger.getInstance().error("Erreur envoi UDP → " + addr + " : " + e.getMessage());
            }
        }
    }

    // -----------------------------------------------------------------------
    // Thread d'enregistrement
    // -----------------------------------------------------------------------

    /**
     * Blocking loop that waits for 4-byte registration datagrams from clients.
     * <p>
     * Registration protocol: when a match starts, each client sends a UDP datagram
     * containing its 4-byte integer client ID. The server maps that ID to the
     * source {@link InetSocketAddress} so it knows where to send future position packets.
     * <p>
     * The loop exits naturally when {@link #stop()} closes the socket, causing
     * {@code socket.receive()} to throw an {@link java.io.IOException}.
     * The {@code if (!socket.isClosed())} guard prevents logging a spurious error
     * on intentional shutdown.
     */
    private void listenForRegistrations() {
        byte[]         buf    = new byte[4];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        while (!socket.isClosed()) {
            try {
                socket.receive(packet);
                int clientId = UdpPositionPacket.deserializeRegistration(packet.getData());
                InetSocketAddress addr = new InetSocketAddress(
                        packet.getAddress(), packet.getPort());
                // ConcurrentHashMap: safe to update from this thread while broadcast() reads it
                clientAddresses.put(clientId, addr);
                Logger.getInstance().info(
                        "UDP enregistré — clientId=" + clientId + " @ " + addr);
            } catch (IOException e) {
                if (!socket.isClosed()) {
                    Logger.getInstance().error("Erreur enregistrement UDP : " + e.getMessage());
                }
            }
        }
    }
}
