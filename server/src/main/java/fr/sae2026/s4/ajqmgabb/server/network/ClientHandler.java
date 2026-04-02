package fr.sae2026.s4.ajqmgabb.server.network;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.network.command.MessageRouter;

import java.io.*;
import java.net.Socket;

/**
 * Dedicated I/O thread for a single connected client.
 * <p>
 * Reads binary messages in a tight loop and dispatches them to
 * {@link MessageRouter} (Command pattern). The {@code finally} block in
 * {@link #run()} guarantees the socket is closed even on unexpected errors,
 * and calls {@link BombermanServer#removeClient} so the registry stays consistent.
 * <p>
 * {@link #send(Message)} is {@code synchronized} to prevent interleaved writes
 * when multiple threads (game loop, other handlers via lobby broadcast) send
 * to this client concurrently.
 */
public class ClientHandler extends Thread {

    private final Socket          socket;
    private final BombermanServer server;
    private DataInputStream       in;
    private DataOutputStream      out;

    private int    clientId;
    private String pseudo  = "Inconnu";
    private String lobbyId;

    /**
     * @param socket the accepted client socket
     * @param server reference to the owning server (used for lobby lookups and cleanup)
     */
    public ClientHandler(Socket socket, BombermanServer server) {
        this.socket = socket;
        this.server = server;
    }

    /**
     * I/O loop: reads one binary {@link Message} at a time and routes it.
     * <p>
     * Streams are buffered to reduce system-call overhead. An {@link java.io.IOException}
     * (including EOF when the client disconnects) exits the loop and cleanup happens
     * in the {@code finally} block.
     */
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

    /**
     * Serialises and sends a message to this client.
     * Synchronised to avoid write interleaving when the game loop and other
     * handler threads broadcast to this client at the same time.
     *
     * @param message the message to send
     */
    public synchronized void send(Message message) {
        try {
            message.send(out);
        } catch (IOException e) {
            Logger.getInstance().error("Erreur envoi à " + pseudo + " : " + e.getMessage());
            closeConnection();
        }
    }

    /**
     * Unregisters this handler from the server and closes all I/O resources.
     * Idempotent: safe to call multiple times (stream/socket close is a no-op if already closed).
     */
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
