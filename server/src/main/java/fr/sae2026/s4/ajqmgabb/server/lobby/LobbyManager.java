package fr.sae2026.s4.ajqmgabb.server.lobby;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Registre de tous les salons actifs sur le serveur. Thread-safe. */
public class LobbyManager {

    private final Map<String, Lobby> lobbies = new ConcurrentHashMap<>();

    public Lobby createLobby(String name) {
        String id    = UUID.randomUUID().toString().substring(0, 8);
        Lobby  lobby = new Lobby(id, name);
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
}
