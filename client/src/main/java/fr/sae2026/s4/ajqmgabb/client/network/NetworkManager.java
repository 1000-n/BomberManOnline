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
 * Pattern Singleton + Observateur.
 *
 * Point d'entrée unique pour toute communication réseau côté client.
 * - connect() ouvre la socket et démarre le thread d'écoute (daemon).
 * - send() est thread-safe (synchronized sur l'OutputStream).
 * - Les messages reçus sont notifiés aux observateurs sur le thread JavaFX
 *   via Platform.runLater(), jamais sur le thread réseau.
 *
 * Usage :
 *   NetworkManager nm = NetworkManager.getInstance();
 *   nm.addObserver(monControleur);
 *   nm.connect("localhost", 5555);
 *   nm.send(new ConnectMessage("Alice"));
 */
public class NetworkManager {

    private static volatile NetworkManager instance;

    private Socket           socket;
    private DataOutputStream out;
    private volatile boolean connected    = false;
    private String           serverHost;
    private int              serverTcpPort;

    private DatagramSocket            udpSocket;
    private volatile long             lastUdpFrame = -1;
    private final List<NetworkObserver>      observers    = new CopyOnWriteArrayList<>();
    private final List<UdpPositionObserver>  udpObservers = new CopyOnWriteArrayList<>();

    private NetworkManager() {}

    /** Double-checked locking — Singleton thread-safe. */
    public static NetworkManager getInstance() {
        if (instance == null) {
            synchronized (NetworkManager.class) {
                if (instance == null) instance = new NetworkManager();
            }
        }
        return instance;
    }

    // -----------------------------------------------------------------------
    // Connexion
    // -----------------------------------------------------------------------

    /**
     * Ouvre la connexion TCP et démarre le thread d'écoute.
     * Doit être appelé depuis un thread non-JavaFX (ex. : tâche Task).
     */
    public void connect(String host, int port) throws IOException {
        this.serverHost    = host;
        this.serverTcpPort = port;
        socket    = new Socket(host, port);
        out       = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        connected = true;
        Logger.getInstance().info("Connecté à " + host + ":" + port);

        Thread listener = new Thread(this::listenLoop, "network-listener");
        listener.setDaemon(true);
        listener.start();
    }

    // -----------------------------------------------------------------------
    // Envoi
    // -----------------------------------------------------------------------

    /** Sérialise et envoie un message. Thread-safe. */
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
    // Thread d'écoute
    // -----------------------------------------------------------------------

    private void listenLoop() {
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(socket.getInputStream()))) {

            while (connected && !socket.isClosed()) {
                Message msg = Message.readFrom(in);
                notifyObservers(msg);
            }
        } catch (IOException e) {
            if (connected) {
                Logger.getInstance().error("Connexion perdue : " + e.getMessage());
                handleDisconnect();
            }
        }
    }

    private void handleDisconnect() {
        connected = false;
        stopUdp();
        for (NetworkObserver obs : observers) {
            Platform.runLater(obs::onDisconnected);
        }
    }

    private void notifyObservers(Message msg) {
        for (NetworkObserver obs : observers) {
            Platform.runLater(() -> obs.onMessage(msg));
        }
    }

    // -----------------------------------------------------------------------
    // Gestion des observateurs
    // -----------------------------------------------------------------------

    public void addObserver(NetworkObserver observer)    { observers.add(observer); }
    public void removeObserver(NetworkObserver observer) { observers.remove(observer); }

    // -----------------------------------------------------------------------
    // Couche UDP
    // -----------------------------------------------------------------------

    /**
     * Ouvre le socket UDP, envoie le paquet d'enregistrement au serveur
     * et démarre le thread de réception. Appelé au démarrage d'une partie en ligne.
     */
    public void startUdp(int clientId) {
        try {
            udpSocket    = new DatagramSocket();
            lastUdpFrame = -1;

            // Enregistrement : informe le serveur de notre adresse UDP
            byte[]          reg    = UdpPositionPacket.serializeRegistration(clientId);
            InetAddress     addr   = InetAddress.getByName(serverHost);
            int             udpPort = serverTcpPort + 1;
            udpSocket.send(new DatagramPacket(reg, reg.length, addr, udpPort));

            Thread t = new Thread(this::udpReceiveLoop, "udp-receiver");
            t.setDaemon(true);
            t.start();

            Logger.getInstance().info("UDP démarré — enregistrement envoyé au port " + udpPort);
        } catch (IOException e) {
            Logger.getInstance().error("Erreur démarrage UDP : " + e.getMessage());
        }
    }

    /** Arrête la réception UDP. Le thread se termine sur la fermeture du socket. */
    public void stopUdp() {
        if (udpSocket != null && !udpSocket.isClosed()) {
            udpSocket.close();
        }
    }

    private void udpReceiveLoop() {
        byte[]         buf    = new byte[1024];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        while (udpSocket != null && !udpSocket.isClosed()) {
            try {
                udpSocket.receive(packet);
                UdpPositionPacket pos = UdpPositionPacket.deserialize(
                        packet.getData(), packet.getLength());
                // Ignorer les paquets hors-ordre (frame < dernière frame vue)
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
    // État
    // -----------------------------------------------------------------------

    public boolean isConnected() { return connected; }

    public void disconnect() {
        connected = false;
        stopUdp();
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }
}