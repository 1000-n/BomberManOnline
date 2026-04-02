package fr.sae2026.s4.ajqmgabb.client.network;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.udp.UdpPositionPacket;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import javafx.application.Platform;

import java.io.*;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The central networking hub for the client application.
 * <p>
 * This class implements a combination of the <b>Singleton</b> and <b>Observer</b> design patterns.
 * It acts as the single entry point for all client-to-server communications, handling both:
 * <ul>
 * <li><b>TCP (Reliable):</b> Used for critical game states, chat, bomb placements, and lobby management.</li>
 * <li><b>UDP (Fast/Unreliable):</b> Used exclusively for high-frequency player coordinate updates where freshness matters more than guaranteed delivery.</li>
 * </ul>
 * <p>
 * <b>Pedagogical Note on Threading:</b> Networking relies heavily on blocking I/O (waiting for data).
 * Therefore, listening loops run on dedicated background "Daemon" threads to prevent the JavaFX UI from freezing.
 * Whenever data is received, it is dispatched back to the UI thread using {@code Platform.runLater()}.
 */
public class NetworkManager {

    /** * The Singleton instance. Marked as {@code volatile} to ensure memory visibility across threads
     * during the Double-Checked Locking initialization process.
     */
    private static volatile NetworkManager instance;

    // TCP Components
    private Socket           socket;
    private DataOutputStream out;
    private volatile boolean connected    = false;
    private String           serverHost;
    private int              serverTcpPort;

    // UDP Components
    private DatagramSocket            udpSocket;

    /** Tracks the latest UDP frame received. Used to discard out-of-order/delayed packets. */
    private volatile long             lastUdpFrame = -1;

    /** * Thread-safe lists for observers.
     * {@link CopyOnWriteArrayList} is used because observers might be added/removed while
     * the list is actively being iterated over to notify them of an incoming message, preventing ConcurrentModificationException.
     */
    private final List<NetworkObserver>      observers    = new CopyOnWriteArrayList<>();
    private final List<UdpPositionObserver>  udpObservers = new CopyOnWriteArrayList<>();

    /** Private constructor to enforce the Singleton pattern. */
    private NetworkManager() {}

    /**
     * Retrieves the global instance of the NetworkManager.
     * Uses the <b>Double-Checked Locking</b> pattern for thread safety: it avoids the overhead of
     * a synchronized block on every call, only synchronizing the very first time the instance is created.
     *
     * @return The Singleton instance.
     */
    public static NetworkManager getInstance() {
        if (instance == null) {
            synchronized (NetworkManager.class) {
                if (instance == null) instance = new NetworkManager();
            }
        }
        return instance;
    }

    // -----------------------------------------------------------------------
    // Connection Management
    // -----------------------------------------------------------------------

    /**
     * Opens the TCP connection to the server and spawns the background listening thread.
     * <p>
     * <i>Warning:</i> This method blocks while resolving the host and establishing the socket.
     * It should ideally be called from a background thread (e.g., a JavaFX Task or custom Thread)
     * to avoid freezing the main menu UI.
     *
     * @param host The IP address or hostname of the server.
     * @param port The TCP port the server is listening on.
     * @throws IOException If the connection is refused or the host is unreachable.
     */
    public void connect(String host, int port) throws IOException {
        this.serverHost    = host;
        this.serverTcpPort = port;

        socket    = new Socket(host, port);
        out       = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        connected = true;
        Logger.getInstance().info("Connecté à " + host + ":" + port);

        // Start the continuous TCP listening loop on a background thread
        Thread listener = new Thread(this::listenLoop, "network-listener");
        listener.setDaemon(true); // Ensures the JVM can shut down even if this thread is running
        listener.start();
    }

    // -----------------------------------------------------------------------
    // Sending Data (TCP)
    // -----------------------------------------------------------------------

    /**
     * Serializes and transmits a message to the server over TCP.
     * This method is thread-safe. Because multiple controllers (e.g., Chat, Movement, Bomb)
     * might try to send messages at the exact same millisecond, the {@code synchronized (out)}
     * block ensures the byte streams don't get interleaved and corrupted.
     *
     * @param message The message object to send.
     */
    public void send(Message message) {
        if (!connected) {
            Logger.getInstance().error("Envoi impossible : pas connecté.");
            return;
        }
        try {
            synchronized (out) {
                message.send(out);
            }
        } catch (IOException e) {
            Logger.getInstance().error("Erreur envoi : " + e.getMessage());
            handleDisconnect();
        }
    }

    // -----------------------------------------------------------------------
    // TCP Listening Loop
    // -----------------------------------------------------------------------

    /**
     * The core TCP background loop.
     * It continuously blocks on {@code in.read()} waiting for the next message from the server.
     * Once fully deserialized, it pushes the message to the observer notification queue.
     */
    private void listenLoop() {
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(socket.getInputStream()))) {

            while (connected && !socket.isClosed()) {
                Message msg = Message.readFrom(in);
                notifyObservers(msg);
            }
        } catch (IOException e) {
            // An IOException here usually means the server crashed or the socket was closed
            if (connected) {
                Logger.getInstance().error("Connexion perdue : " + e.getMessage());
                handleDisconnect();
            }
        }
    }

    /**
     * Safely handles unexpected disconnections, shutting down dependent systems like UDP,
     * and informing UI controllers so they can return the user to the main menu.
     */
    private void handleDisconnect() {
        connected = false;
        stopUdp();
        for (NetworkObserver obs : observers) {
            Platform.runLater(obs::onDisconnected);
        }
    }

    /**
     * Dispatches a received TCP message to all registered observers.
     * Crucially, the execution is pushed to {@code Platform.runLater()} to ensure that
     * controllers update JavaFX UI components safely on the main Application Thread.
     */
    private void notifyObservers(Message msg) {
        for (NetworkObserver obs : observers) {
            Platform.runLater(() -> obs.onMessage(msg));
        }
    }

    // -----------------------------------------------------------------------
    // Observer Management
    // -----------------------------------------------------------------------

    public void addObserver(NetworkObserver observer)    { observers.add(observer); }
    public void removeObserver(NetworkObserver observer) { observers.remove(observer); }

    // -----------------------------------------------------------------------
    // UDP Layer (High-Frequency Positions)
    // -----------------------------------------------------------------------

    /**
     * Initializes the UDP socket and starts the UDP receiver thread.
     * Because UDP is connectionless, the client must first send a "Registration Packet"
     * to the server so the server knows which IP/Port to send UDP updates to for this specific client ID.
     *
     * @param clientId The network ID of the local player.
     */
    public void startUdp(int clientId) {
        try {
            udpSocket    = new DatagramSocket();
            lastUdpFrame = -1;

            // Registration: Inform the server of our UDP return address
            byte[]          reg    = UdpPositionPacket.serializeRegistration(clientId);
            InetAddress     addr   = InetAddress.getByName(serverHost);
            int             udpPort = serverTcpPort + 1; // Server UDP port is explicitly configured as TCP+1
            udpSocket.send(new DatagramPacket(reg, reg.length, addr, udpPort));

            Thread t = new Thread(this::udpReceiveLoop, "udp-receiver");
            t.setDaemon(true);
            t.start();

            Logger.getInstance().info("UDP démarré — enregistrement envoyé au port " + udpPort);
        } catch (IOException e) {
            Logger.getInstance().error("Erreur démarrage UDP : " + e.getMessage());
        }
    }

    /** Stops the UDP receiver. Closing the socket automatically breaks the blocking receive loop. */
    public void stopUdp() {
        if (udpSocket != null && !udpSocket.isClosed()) {
            udpSocket.close();
        }
    }

    /**
     * The core UDP background loop.
     * It receives raw datagrams and deserializes them.
     * <p>
     * <b>Pedagogical Note:</b> UDP packets can arrive out of order. If the server sends frame 5,
     * then frame 6, they might arrive as 6 then 5 due to network routing.
     * The {@code pos.frameNumber() > lastUdpFrame} check ensures that we drop older packets (frame 5)
     * if we have already processed a newer reality (frame 6). Freshness is more important than completeness here.
     */
    private void udpReceiveLoop() {
        byte[]         buf    = new byte[1024];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);

        while (udpSocket != null && !udpSocket.isClosed()) {
            try {
                udpSocket.receive(packet);
                UdpPositionPacket pos = UdpPositionPacket.deserialize(
                        packet.getData(), packet.getLength());

                // Ignore delayed/out-of-order packets. Only process the newest data.
                if (pos.frameNumber() > lastUdpFrame) {
                    lastUdpFrame = pos.frameNumber();
                    notifyUdpObservers(pos);
                }
            } catch (IOException e) {
                if (udpSocket != null && !udpSocket.isClosed()) {
                    Logger.getInstance().error("Erreur réception UDP : " + e.getMessage());
                }
            }
        }
    }

    private void notifyUdpObservers(UdpPositionPacket packet) {
        final UdpPositionPacket.PlayerPos[] positions = packet.positions();
        final long frame = packet.frameNumber();
        for (UdpPositionObserver obs : udpObservers) {
            Platform.runLater(() -> obs.onUdpPositions(frame, positions));
        }
    }

    public void addUdpObserver(UdpPositionObserver observer)    { udpObservers.add(observer); }
    public void removeUdpObserver(UdpPositionObserver observer) { udpObservers.remove(observer); }

    // -----------------------------------------------------------------------
    // State & Cleanup
    // -----------------------------------------------------------------------

    public boolean isConnected() { return connected; }

    /**
     * Cleanly severs all network connections and closes sockets, freeing system ports.
     */
    public void disconnect() {
        connected = false;
        stopUdp();
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }
}