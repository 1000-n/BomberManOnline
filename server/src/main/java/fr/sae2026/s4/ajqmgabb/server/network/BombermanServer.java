package fr.sae2026.s4.ajqmgabb.server.network;

import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Main TCP server: accepts incoming connections and spawns a {@link ClientHandler}
 * thread for each one.
 * <p>
 * Also owns the {@link UdpGameBroadcaster} (UDP port = TCP port + 1) and the
 * {@link LobbyManager}. Both are long-lived and shared across all handlers.
 * <p>
 * The client list is backed by {@link Collections#synchronizedList(List)} so that
 * {@link #removeClient} and {@link #broadcastLobbyList} can iterate safely
 * from different handler threads.
 */
public class BombermanServer {

    private final int                 port;
    private ServerSocket              serverSocket;
    private final List<ClientHandler> clients        = Collections.synchronizedList(new ArrayList<>());
    private final LobbyManager        lobbyManager   = new LobbyManager(this);
    private final UdpGameBroadcaster  udpBroadcaster;
    private volatile boolean          isRunning      = true;

    /**
     * @param port TCP port to listen on; UDP broadcaster uses {@code port + 1}
     */
    public BombermanServer(int port) {
        this.port           = port;
        this.udpBroadcaster = new UdpGameBroadcaster(port + 1);
    }

    /**
     * Starts the UDP broadcaster and enters the TCP accept loop.
     * <p>
     * For each accepted socket a new {@link ClientHandler} thread is created and started.
     * The loop runs until {@link #stop()} is called (which closes the server socket and
     * causes {@code accept()} to throw, exiting the loop cleanly).
     */
    public void start() {
        udpBroadcaster.start();
        try {
            serverSocket = new ServerSocket(port);
            Logger.getInstance().info("Serveur lancé sur le port " + port + " (UDP: " + (port + 1) + ")");

            while (isRunning) {
                Socket socket = serverSocket.accept();
                Logger.getInstance().info("Nouveau client : " + socket.getInetAddress());
                ClientHandler handler = new ClientHandler(socket, this);
                clients.add(handler);
                handler.start();
            }
        } catch (IOException e) {
            if (isRunning) Logger.getInstance().error("Erreur serveur : " + e.getMessage());
        } finally {
            stop();
        }
    }

    /**
     * Sends the current lobby list to every client that is not inside a lobby
     * (i.e., clients browsing the main menu).
     * The {@code synchronized} block ensures the iteration over the shared client
     * list is atomic with respect to concurrent adds/removes.
     */
    public void broadcastLobbyList() {
        LobbyListMessage msg = lobbyManager.buildLobbyListMessage();
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client.getLobbyId() == null) {
                    client.send(msg);
                }
            }
        }
    }

    /**
     * Called by a {@link ClientHandler} when its socket is closed (normal disconnect or error).
     * <p>
     * Removes the client from the registry, then from its lobby.
     * If the lobby becomes empty it is deleted; otherwise the remaining members
     * receive an updated {@link fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage}.
     *
     * @param handler the disconnecting client
     */
    public void removeClient(ClientHandler handler) {
        clients.remove(handler);
        if (handler.getLobbyId() != null) {
            Lobby lobby = lobbyManager.getLobby(handler.getLobbyId());
            if (lobby != null) {
                lobby.handlePlayerDisconnect(handler);
                if (lobby.getPlayerCount() == 0) {
                    lobbyManager.removeLobby(lobby.getId());
                    Logger.getInstance().info("Salon supprimé (vide) : " + lobby.getName());
                } else {
                    lobby.broadcast(lobby.buildUpdateMessage());
                }
                broadcastLobbyList();
            }
        }
    }

    public LobbyManager      getLobbyManager()    { return lobbyManager;   }
    public UdpGameBroadcaster getUdpBroadcaster() { return udpBroadcaster; }

    /**
     * Stops the server: closes the UDP socket and the TCP server socket.
     * The accept loop in {@link #start()} will exit as soon as the server socket closes.
     */
    public void stop() {
        isRunning = false;
        udpBroadcaster.stop();
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) {}
    }
}
