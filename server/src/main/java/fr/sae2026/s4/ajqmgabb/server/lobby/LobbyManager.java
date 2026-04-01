package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage.LobbyEntry;
import fr.sae2026.s4.ajqmgabb.server.network.BombermanServer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Registre de tous les salons actifs sur le serveur. Thread-safe. */
public class LobbyManager {

    private final Map<String, Lobby> lobbies = new ConcurrentHashMap<>();
    private final BombermanServer    server;

    public LobbyManager(BombermanServer server) {
        this.server = server;
    }

    public Lobby createLobby(String name) {
        String id    = UUID.randomUUID().toString().substring(0, 8);
        Lobby  lobby = new Lobby(id, name, server);
        lobbies.put(id, lobby);
        return lobby;
    }

    public Lobby createLobby(String name, int aiCount) {
        Lobby lobby = createLobby(name);
        lobby.setAiCount(aiCount);
        return lobby;
    }

    public Lobby getLobby(String id) {
        return id != null ? lobbies.get(id) : null;
    }

    public List<Lobby> getLobbies() {
        return new ArrayList<>(lobbies.values());
    }

    public void removeLobby(String id) {
        lobbies.remove(id);
    }

    public LobbyListMessage buildLobbyListMessage() {
        List<LobbyEntry> entries = new ArrayList<>();
        for (Lobby lobby : lobbies.values()) {
            String status;
            if (lobby.isInGame()) {
                status = "[PARTIE EN COURS]";
            } else if (lobby.getPlayerCount() >= lobby.getMaxPlayers()) {
                status = "[PLEIN]";
            } else {
                status = "[EN ATTENTE]";
            }
            entries.add(new LobbyEntry(
                    lobby.getId(),
                    lobby.getName() + " \t " + status,
                    lobby.getPlayerCount(),
                    lobby.getMaxPlayers()
            ));
        }
        return new LobbyListMessage(entries);
    }
}
