package fr.sae2026.s4.ajqmgabb.server;

import fr.sae2026.s4.ajqmgabb.common.logger.Logger;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.messages.PlayerMoveMessage.Direction;
import fr.sae2026.s4.ajqmgabb.server.command.CommandRegistry;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * Thread gérant la connexion réseau avec un client.
 * Lit les messages entrants et les route via {@link CommandRegistry} (pattern Commande).
 *
 * <p>Thread-safe : les champs modifiés par d'autres threads sont {@code volatile}.</p>
 */
public class ClientHandler extends Thread {

    private final Socket socket;
    private final Server server;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    // Identité
    private int playerId;
    private volatile String pseudo = "Inconnu";

    // État lobby
    private volatile Lobby currentLobby;
    private volatile boolean ready = false;
    private volatile boolean initAcknowledged = false;

    // Intentions de jeu (écrites par ce thread, lues par GameSession)
    private volatile Direction pendingMove = null;
    private volatile boolean pendingBombPlace = false;

    public ClientHandler(Socket socket, Server server, int playerId) {
        this.socket = socket;
        this.server = server;
        this.playerId = playerId;
        setDaemon(true);
        setName("ClientHandler-" + playerId);
    }

    @Override
    public void run() {
        try {
            // ObjectOutputStream AVANT ObjectInputStream pour éviter le deadlock
            out = new ObjectOutputStream(socket.getOutputStream());
            in  = new ObjectInputStream(socket.getInputStream());

            Logger.getInstance().info("Client connecté : " + socket.getInetAddress() + " (id=" + playerId + ")");

            // Envoyer la liste des salons immédiatement à la connexion
            server.sendLobbyList(this);

            while (!socket.isClosed()) {
                Message message = (Message) in.readObject();
                CommandRegistry.get(message.getType()).execute(message, this, server);
            }

        } catch (IOException | ClassNotFoundException e) {
            Logger.getInstance().info("Client déconnecté (id=" + playerId + ") : " + e.getMessage());
        } finally {
            disconnect();
        }
    }

    /** Envoie un message au client. Thread-safe. */
    public synchronized void send(Message message) {
        try {
            out.writeObject(message);
            out.flush();
            out.reset(); // évite la mise en cache des objets par ObjectOutputStream
        } catch (IOException e) {
            Logger.getInstance().warning("Envoi impossible au client " + playerId + " : " + e.getMessage());
        }
    }

    private void disconnect() {
        server.removeClient(this);
        if (currentLobby != null) currentLobby.removePlayer(this);
        try { socket.close(); } catch (IOException ignored) {}
    }

    // --- Gestion des intentions de jeu ---
    public void clearPendingActions() {
        pendingMove = null;
        pendingBombPlace = false;
    }

    // Getters / Setters
    public int getPlayerId() { return playerId; }
    public String getPseudo() { return pseudo; }
    public void setPseudo(String pseudo) { this.pseudo = pseudo; }
    public Lobby getCurrentLobby() { return currentLobby; }
    public void setCurrentLobby(Lobby lobby) { this.currentLobby = lobby; }
    public boolean isReady() { return ready; }
    public void setReady(boolean ready) { this.ready = ready; }
    public boolean isInitAcknowledged() { return initAcknowledged; }
    public void setInitAcknowledged(boolean ack) { this.initAcknowledged = ack; }
    public Direction getPendingMove() { return pendingMove; }
    public void setPendingMove(Direction direction) { this.pendingMove = direction; }
    public boolean isPendingBombPlace() { return pendingBombPlace; }
    public void setPendingBombPlace(boolean place) { this.pendingBombPlace = place; }
}
