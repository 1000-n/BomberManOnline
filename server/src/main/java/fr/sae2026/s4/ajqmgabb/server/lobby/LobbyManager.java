package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage.LobbyEntry;
import fr.sae2026.s4.ajqmgabb.server.network.BombermanServer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of all active lobbies on the server.
 * <p>
 * Backed by a {@link ConcurrentHashMap} so reads and structural updates
 * from multiple {@link fr.sae2026.s4.ajqmgabb.server.network.ClientHandler} threads
 * are thread-safe without external locking.
 */
public class LobbyManager {

    private final Map<String, Lobby>  lobbies = new ConcurrentHashMap<>();
    private final BombermanServer     server;

    /**
     * @param server the owning server, kept for callbacks such as broadcasting the lobby list
     */
    public LobbyManager(BombermanServer server) {
        this.server = server;
    }

    public BombermanServer getServer() { return server; }

    /**
     * Creates a new lobby with an auto-generated 8-character ID.
     *
     * @param name display name for the lobby
     * @return the newly created {@link Lobby}
     */
    public Lobby createLobby(String name) {
        String id    = UUID.randomUUID().toString().substring(0, 8);
        Lobby  lobby = new Lobby(id, name);
        lobbies.put(id, lobby);
        return lobby;
    }

    /**
     * Creates a new lobby pre-configured with a fixed number of AI bots.
     *
     * @param name    display name for the lobby
     * @param aiCount number of AI players to add when the match starts
     * @return the newly created {@link Lobby}
     */
    public Lobby createLobby(String name, int aiCount) {
        Lobby lobby = createLobby(name);
        lobby.setAiCount(aiCount);
        return lobby;
    }

    /**
     * Looks up a lobby by its ID.
     *
     * @param id the lobby identifier, or {@code null}
     * @return the matching {@link Lobby}, or {@code null} if not found
     */
    public Lobby getLobby(String id) {
        return id != null ? lobbies.get(id) : null;
    }

    /**
     * Returns a snapshot of all active lobbies.
     * Modifying the returned list does not affect the registry.
     *
     * @return a new list containing all current lobbies
     */
    public List<Lobby> getLobbies() {
        return new ArrayList<>(lobbies.values());
    }

    /**
     * Removes a lobby from the registry (typically when it becomes empty).
     *
     * @param id the lobby identifier to remove
     */
    public void removeLobby(String id) {
        lobbies.remove(id);
    }

    /**
     * Builds the {@link LobbyListMessage} sent to clients in the main menu.
     * <p>
     * Status labels in the display title follow this priority:
     * <ol>
     *   <li>{@code [PARTIE EN COURS]} — lobby is actively playing</li>
     *   <li>{@code [PLEIN]} — lobby is at maximum capacity</li>
     *   <li>{@code [EN ATTENTE]} — lobby is open for new players</li>
     * </ol>
     *
     * @return a message listing all lobbies with their current status
     */
    public LobbyListMessage buildLobbyListMessage() {
        List<LobbyEntry> entries = new ArrayList<>();
        for (Lobby lobby : lobbies.values()) {
            String status;
            if (lobby.getState() == LobbyState.IN_GAME) {
                status = "[PARTIE EN COURS]";
            } else if (lobby.getPlayerCount() >= lobby.getMaxPlayers()) {
                status = "[PLEIN]";
            } else {
                status = "[EN ATTENTE]";
            }
            String displayTitle = lobby.getName() + " \t " + status;
            entries.add(new LobbyEntry(
                    lobby.getId(),
                    displayTitle,
                    lobby.getPlayerCount(),
                    lobby.getMaxPlayers()
            ));
        }
        return new LobbyListMessage(entries);
    }
}
