package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.server.ClientHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Gère l'ensemble des salons disponibles sur le serveur.
 * Thread-safe : la liste de salons est protégée.
 */
public class LobbyManager {

    private static final int DEFAULT_MAX_PLAYERS = 4;
    private static final int DEFAULT_LOBBY_COUNT = 5;

    private final List<Lobby> lobbies;
    private final AtomicInteger idCounter = new AtomicInteger(0);

    public LobbyManager() {
        lobbies = Collections.synchronizedList(new ArrayList<>());
        // Créer les salons par défaut au démarrage
        for (int i = 0; i < DEFAULT_LOBBY_COUNT; i++) {
            lobbies.add(new Lobby(idCounter.getAndIncrement(), "Arena-" + i, DEFAULT_MAX_PLAYERS));
        }
    }

    public Lobby getLobby(int id) {
        synchronized (lobbies) {
            return lobbies.stream().filter(l -> l.getId() == id).findFirst().orElse(null);
        }
    }

    /** Retourne le salon dans lequel se trouve ce handler, ou null. */
    public Lobby getLobbyOf(ClientHandler handler) {
        return handler.getCurrentLobby();
    }

    public void removeFromCurrentLobby(ClientHandler handler) {
        Lobby lobby = handler.getCurrentLobby();
        if (lobby != null) {
            lobby.removePlayer(handler);
        }
    }

    public List<Lobby> getLobbies() { return lobbies; }
}
