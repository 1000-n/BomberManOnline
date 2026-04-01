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
 * Boucle d'acceptation des connexions TCP.
 * Crée un ClientHandler par client et maintient la liste thread-safe.
 */
public class BombermanServer {

    private final int                 port;
    private ServerSocket              serverSocket;
    private final List<ClientHandler> clients        = Collections.synchronizedList(new ArrayList<>());
    private final LobbyManager        lobbyManager   = new LobbyManager(this);
    private final UdpGameBroadcaster  udpBroadcaster;
    private volatile boolean          isRunning      = true;

    public BombermanServer(int port) {
        this.port           = port;
        this.udpBroadcaster = new UdpGameBroadcaster(port + 1);
    }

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

    // Actualise les menus de tous les joueurs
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
     * Appelé par ClientHandler à la déconnexion.
     * Retire le client et le sort de son salon.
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

    public void stop() {
        isRunning = false;
        udpBroadcaster.stop();
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) {}
    }
}
