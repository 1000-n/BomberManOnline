package fr.sae2026.s4.ajqmgabb.server;

import fr.sae2026.s4.ajqmgabb.common.GameConfig;
import fr.sae2026.s4.ajqmgabb.common.logger.Logger;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.dto.LobbyInfoDTO;
import fr.sae2026.s4.ajqmgabb.common.network.messages.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.LobbyUpdateMessage;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Serveur principal de Bomberman.
 *
 * <p>Thread principal : accepte les connexions entrantes en boucle infinie.
 * Pour chaque client : crée un {@link ClientHandler} (Thread) et le lance.</p>
 *
 * <p>La liste de clients est thread-safe via {@code Collections.synchronizedList}.</p>
 */
public class Server {

    private final List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());
    private final LobbyManager lobbyManager = new LobbyManager();
    private final AtomicInteger playerIdCounter = new AtomicInteger(0);

    public void start() {
        Logger.getInstance().info("Démarrage du serveur sur le port " + GameConfig.SERVER_PORT);

        try (ServerSocket serverSocket = new ServerSocket(GameConfig.SERVER_PORT)) {
            while (true) {
                Socket socket = serverSocket.accept();
                int id = playerIdCounter.getAndIncrement();
                ClientHandler handler = new ClientHandler(socket, this, id);
                clients.add(handler);
                handler.start();
            }
        } catch (IOException e) {
            Logger.getInstance().error("Erreur serveur : " + e.getMessage());
        }
    }

    /** Supprime un client déconnecté de la liste. Thread-safe. */
    public synchronized void removeClient(ClientHandler handler) {
        clients.remove(handler);
        Logger.getInstance().info("Client retiré (id=" + handler.getPlayerId() + "). Connectés : " + clients.size());
    }

    /** Diffuse un message à tous les clients connectés. */
    public void broadcast(Message message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.send(message);
            }
        }
    }

    /** Envoie la liste complète des salons à un client qui vient de se connecter. */
    public void sendLobbyList(ClientHandler handler) {
        List<LobbyInfoDTO> dtos = lobbyManager.getLobbies().stream()
                .map(Lobby::toDTO)
                .collect(Collectors.toList());
        handler.send(new LobbyListMessage(dtos));
    }

    /** Notifie tous les clients d'une mise à jour d'un salon. */
    public void broadcastLobbyUpdate(Lobby lobby) {
        broadcast(new LobbyUpdateMessage(lobby.toDTO()));
    }

    public LobbyManager getLobbyManager() { return lobbyManager; }
    public List<ClientHandler> getClients() { return clients; }
}
