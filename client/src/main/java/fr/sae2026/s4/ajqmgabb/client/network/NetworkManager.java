package fr.sae2026.s4.ajqmgabb.client.network;

import fr.sae2026.s4.ajqmgabb.common.logger.Logger;
import fr.sae2026.s4.ajqmgabb.common.network.Message;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Gestionnaire réseau côté client — unique point de contact avec le serveur.
 *
 * <p>Patterns utilisés :</p>
 * <ul>
 *   <li><b>Singleton</b> : une seule instance dans toute l'application.</li>
 *   <li><b>Observateur</b> : les contrôleurs s'abonnent via {@link #addListener(MessageListener)}
 *       et reçoivent les messages dans {@link MessageListener#onMessage(Message)}.</li>
 * </ul>
 *
 * <p>Un thread secondaire écoute en permanence le serveur (non-bloquant pour JavaFX).
 * Les mises à jour de l'UI doivent être faites via {@code Platform.runLater()} dans les listeners.</p>
 */
public class NetworkManager {

    private static volatile NetworkManager instance;

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Thread listenerThread;

    // CopyOnWriteArrayList : thread-safe pour itération + ajout/suppression concurrent
    private final List<MessageListener> listeners = new CopyOnWriteArrayList<>();

    private NetworkManager() {}

    /** Retourne l'instance unique (double-checked locking, thread-safe). */
    public static NetworkManager getInstance() {
        if (instance == null) {
            synchronized (NetworkManager.class) {
                if (instance == null) {
                    instance = new NetworkManager();
                }
            }
        }
        return instance;
    }

    /**
     * Ouvre la connexion TCP avec le serveur et démarre le thread d'écoute.
     *
     * @param host adresse du serveur
     * @param port port du serveur
     * @throws IOException si la connexion échoue
     */
    public void connect(String host, int port) throws IOException {
        socket = new Socket(host, port);
        out = new ObjectOutputStream(socket.getOutputStream());
        in  = new ObjectInputStream(socket.getInputStream());
        Logger.getInstance().info("Connecté au serveur " + host + ":" + port);
        startListening();
    }

    /** Démarre le thread secondaire qui écoute les messages du serveur. */
    private void startListening() {
        listenerThread = new Thread(() -> {
            try {
                while (!socket.isClosed()) {
                    Message message = (Message) in.readObject();
                    notifyListeners(message);
                }
            } catch (IOException | ClassNotFoundException e) {
                Logger.getInstance().warning("Connexion perdue : " + e.getMessage());
                notifyDisconnected();
            }
        }, "NetworkManager-Listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    /**
     * Envoie un message au serveur. Thread-safe.
     *
     * @param message le message à envoyer
     */
    public synchronized void send(Message message) {
        try {
            out.writeObject(message);
            out.flush();
            out.reset();
        } catch (IOException e) {
            Logger.getInstance().error("Envoi impossible : " + e.getMessage());
        }
    }

    /** Notifie tous les listeners d'un message reçu. */
    private void notifyListeners(Message message) {
        for (MessageListener listener : listeners) {
            listener.onMessage(message);
        }
    }

    /** Notifie une déconnexion (null = signal de déconnexion pour les listeners). */
    private void notifyDisconnected() {
        for (MessageListener listener : listeners) {
            listener.onMessage(null);
        }
    }

    /**
     * Abonne un contrôleur aux messages réseau.
     * Penser à appeler {@link #removeListener(MessageListener)} dans {@code cleanup()}.
     */
    public void addListener(MessageListener listener) { listeners.add(listener); }
    public void removeListener(MessageListener listener) { listeners.remove(listener); }

    public void disconnect() {
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }

    public boolean isConnected() { return socket != null && !socket.isClosed(); }
}
