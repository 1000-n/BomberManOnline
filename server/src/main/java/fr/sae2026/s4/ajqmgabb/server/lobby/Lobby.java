package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Represents a game lobby that transitions from a waiting room to an active match.
 * <p>
 * Thread-safety contract:
 * <ul>
 *   <li>{@link #addPlayer}, {@link #removePlayer}, {@link #toggleReady}, {@link #allReady},
 *       {@link #cancelCountdown}, {@link #resetAfterGame}, {@link #recordAck},
 *       and {@link #buildUpdateMessage} are all {@code synchronized} on the lobby instance.</li>
 *   <li>{@link #broadcast} iterates over a {@link java.util.concurrent.CopyOnWriteArrayList}
 *       and is therefore safe to call without holding the lobby lock.</li>
 *   <li>{@link #state} and {@link #gameSession} are {@code volatile} for visibility
 *       across threads that read them without holding the lock.</li>
 * </ul>
 */
public class Lobby {

    public static final int MAX_PLAYERS = 4;

    private final String id;
    private final String name;
    private final List<ClientHandler>  players      = new CopyOnWriteArrayList<>();
    private final Set<ClientHandler>   readyPlayers = Collections.synchronizedSet(new HashSet<>());
    private final Set<ClientHandler>   ackedPlayers = Collections.synchronizedSet(new HashSet<>());
    private volatile LobbyState  state          = LobbyState.WAITING;
    private volatile GameSession gameSession;
    private volatile Thread      countdownThread;
    private int                 aiCount    = 0;
    private int                 width      = 15;
    private int                 height     = 15;
    private GenerationAlgorithm algorithm  = GenerationAlgorithm.DFS;

    /**
     * @param id   unique lobby identifier (short UUID prefix)
     * @param name display name shown in the lobby list
     */
    public Lobby(String id, String name) {
        this.id   = id;
        this.name = name;
    }

    public String     getId()          { return id; }
    public String     getName()        { return name; }
    public int        getPlayerCount() { return players.size(); }
    public int        getMaxPlayers()  { return MAX_PLAYERS; }
    public LobbyState getState()       { return state; }
    public void       setState(LobbyState s) { this.state = s; }
    public GameSession getGameSession()               { return gameSession; }
    public void        setGameSession(GameSession gs) { this.gameSession = gs; }
    public int         getAiCount()                   { return aiCount; }
    public void        setAiCount(int count)          { this.aiCount = count; }
    public List<ClientHandler> getPlayers()           { return players; }
    public int         getWidth()                     { return width; }
    public void        setWidth(int width)            { this.width = width; }
    public int         getHeight()                    { return height; }
    public void        setHeight(int height)          { this.height = height; }
    /** @return the maze generation algorithm chosen when creating this lobby */
    public GenerationAlgorithm getAlgorithm()                        { return algorithm; }
    public void                setAlgorithm(GenerationAlgorithm algo) { this.algorithm = algo; }

    public void setCountdownThread(Thread t) { this.countdownThread = t; }

    /**
     * Attempts to add a player to this lobby.
     *
     * @param player the connecting client
     * @return {@code true} if the player was added; {@code false} if the lobby is full
     *         or not in the {@link LobbyState#WAITING} state
     */
    public synchronized boolean addPlayer(ClientHandler player) {
        if (players.size() >= MAX_PLAYERS || state != LobbyState.WAITING) return false;
        players.add(player);
        return true;
    }

    /**
     * Called by the server when a client's socket closes unexpectedly.
     * Delegates to {@link #removePlayer} for cleanup; provides a semantic distinction
     * from a voluntary {@code LEAVE_LOBBY} message so future disconnect-specific
     * logic (e.g. notifying the game session) can be added here.
     *
     * @param player the disconnected client
     */
    public void handlePlayerDisconnect(ClientHandler player) {
        removePlayer(player);
    }

    /**
     * Removes a player and cleans up their ready/ack entries.
     * If a countdown is in progress when this is called, it is automatically cancelled
     * to prevent starting a match with fewer players than expected.
     *
     * @param player the disconnecting client
     */
    public synchronized void removePlayer(ClientHandler player) {
        players.remove(player);
        readyPlayers.remove(player);
        ackedPlayers.remove(player);
        if (state == LobbyState.STARTING) {
            cancelCountdown();
        }
    }

    /**
     * Toggles the ready state of a player.
     *
     * @param player the client toggling their state
     * @return {@code true} if the player is now ready, {@code false} if they un-readied
     */
    public synchronized boolean toggleReady(ClientHandler player) {
        if (readyPlayers.contains(player)) {
            readyPlayers.remove(player);
            return false;
        } else {
            readyPlayers.add(player);
            return true;
        }
    }

    /**
     * Checks whether all players are ready and the minimum player count is met.
     * <p>
     * In AI mode ({@code aiCount > 0}) a single human player suffices;
     * otherwise at least two humans are required to start.
     *
     * @return {@code true} if the match can proceed to countdown
     */
    public synchronized boolean allReady() {
        int minHumans = aiCount > 0 ? 1 : 2;
        return players.size() >= minHumans && readyPlayers.containsAll(players);
    }

    /**
     * Interrupts the running countdown thread, resets the state to {@link LobbyState#WAITING},
     * and broadcasts the updated lobby info to all members.
     * <p>
     * Safe to call even when no countdown is running (no-op in that case).
     */
    public synchronized void cancelCountdown() {
        Thread t = countdownThread;
        if (t != null) {
            t.interrupt();
            countdownThread = null;
        }
        state = LobbyState.WAITING;
        broadcast(buildUpdateMessage());
    }

    /**
     * Resets the lobby to {@link LobbyState#WAITING} after a match ends.
     * Clears all ready and ACK sets, nullifies the game session reference,
     * and notifies all remaining members of the state change.
     */
    public synchronized void resetAfterGame() {
        readyPlayers.clear();
        ackedPlayers.clear();
        gameSession = null;
        state = LobbyState.WAITING;
        broadcast(buildUpdateMessage());
    }

    /**
     * Records a {@code GAME_INIT_ACK} from a client.
     *
     * @param player the client that sent the ACK
     * @return {@code true} if all players have now acknowledged, meaning the match can start
     */
    public synchronized boolean recordAck(ClientHandler player) {
        ackedPlayers.add(player);
        return ackedPlayers.containsAll(players);
    }

    /**
     * Broadcasts a message to every member currently in this lobby.
     * <p>
     * Iterates over a {@link java.util.concurrent.CopyOnWriteArrayList}, so no lock is needed.
     *
     * @param msg the message to send
     */
    public void broadcast(Message msg) {
        for (ClientHandler p : players) p.send(msg);
    }

    /**
     * Builds the lobby-update snapshot sent to clients.
     * The {@code ready} array is parallel to the {@code pseudos} array:
     * {@code ready[i]} reflects whether {@code players.get(i)} is in the ready set.
     *
     * @return a {@link LobbyUpdateMessage} representing the current lobby state
     */
    public synchronized LobbyUpdateMessage buildUpdateMessage() {
        String[]  pseudos = players.stream().map(ClientHandler::getPseudo).toArray(String[]::new);
        boolean[] ready   = new boolean[players.size()];
        for (int i = 0; i < players.size(); i++) {
            ready[i] = readyPlayers.contains(players.get(i));
        }
        return new LobbyUpdateMessage(id, pseudos, ready, MAX_PLAYERS);
    }
}
