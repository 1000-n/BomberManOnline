package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.dto.LobbyInfoDTO;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Représente un salon d'attente (lobby).
 * Toutes les méthodes modifiant l'état sont synchronisées (thread-safe).
 */
public class Lobby {

    private final int id;
    private final String name;
    private final int maxPlayers;
    private final List<ClientHandler> players;
    private LobbyState state;

    public Lobby(int id, String name, int maxPlayers) {
        this.id = id;
        this.name = name;
        this.maxPlayers = maxPlayers;
        this.players = Collections.synchronizedList(new ArrayList<>());
        this.state = LobbyState.PENDING;
    }

    public synchronized boolean canJoin() {
        return state == LobbyState.PENDING && players.size() < maxPlayers;
    }

    public synchronized void addPlayer(ClientHandler handler) {
        players.add(handler);
        handler.setCurrentLobby(this);
    }

    public synchronized void removePlayer(ClientHandler handler) {
        players.remove(handler);
        handler.setCurrentLobby(null);
    }

    public synchronized void setReady(ClientHandler handler, boolean ready) {
        handler.setReady(ready);
    }

    public synchronized boolean allReady() {
        if (players.size() < 2) return false;
        return players.stream().allMatch(ClientHandler::isReady);
    }

    /** Diffuse un message à tous les joueurs du salon. */
    public void broadcast(Message message) {
        synchronized (players) {
            for (ClientHandler player : players) {
                player.send(message);
            }
        }
    }

    public LobbyInfoDTO toDTO() {
        LobbyInfoDTO.LobbyState dtoState = switch (state) {
            case PENDING, COUNTDOWN -> LobbyInfoDTO.LobbyState.PENDING;
            case STARTED  -> LobbyInfoDTO.LobbyState.STARTED;
            case FINISHED -> players.size() >= maxPlayers
                    ? LobbyInfoDTO.LobbyState.FULL
                    : LobbyInfoDTO.LobbyState.PENDING;
        };
        return new LobbyInfoDTO(id, name, players.size(), maxPlayers, dtoState);
    }

    // Getters
    public int getId() { return id; }
    public String getName() { return name; }
    public int getMaxPlayers() { return maxPlayers; }
    public List<ClientHandler> getPlayers() { return players; }
    public LobbyState getState() { return state; }
    public boolean isStarted() { return state == LobbyState.STARTED; }

    public synchronized void setState(LobbyState state) { this.state = state; }
}
