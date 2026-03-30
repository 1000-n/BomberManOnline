package fr.sae2026.s4.ajqmgabb.server.network;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.network.command.MessageRouter;

import java.io.*;
import java.net.Socket;

/**
 * Thread dédié à un client connecté.
 * Lit les messages binaires en boucle et les dispatche via MessageRouter
 * (pattern Commande). Ferme la connexion dans le bloc finally.
 */
public class ClientHandler extends Thread {

    private final Socket          socket;
    private final BombermanServer server;
    private DataInputStream       in;
    private DataOutputStream      out;

    private int    clientId;
    private String pseudo  = "Inconnu";
    private String lobbyId;

    public ClientHandler(Socket socket, BombermanServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            in  = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));

            while (!socket.isClosed()) {
                Message msg = Message.readFrom(in);
                MessageRouter.getInstance().route(msg, this);
            }
        } catch (IOException e) {
            Logger.getInstance().info("Client déconnecté : " + pseudo);
        } finally {
            closeConnection();
        }
    }

    /** Envoie un message au client. Thread-safe. */
    public synchronized void send(Message message) {
        try {
            message.send(out);
        } catch (IOException e) {
            Logger.getInstance().error("Erreur envoi à " + pseudo + " : " + e.getMessage());
            closeConnection();
        }
    }

    private void closeConnection() {
        server.removeClient(this);
        try {
            if (in     != null) in.close();
            if (out    != null) out.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            Logger.getInstance().error("Erreur fermeture socket.");
        }
    }

    // -----------------------------------------------------------------------
    // Accesseurs
    // -----------------------------------------------------------------------

    public int    getClientId()           { return clientId; }
    public void   setClientId(int id)     { this.clientId = id; }
    public String getPseudo()             { return pseudo; }
    public void   setPseudo(String p)     { this.pseudo = p; }
    public String getLobbyId()            { return lobbyId; }
    public void   setLobbyId(String id)   { this.lobbyId = id; }
    public BombermanServer getServer()    { return server; }
}
