package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Représente un salon d'attente ou une partie en cours.
 * Thread-safe : addPlayer/removePlayer/toggleReady/recordAck sont synchronized.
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
    private int aiCount = 0;
    private int width = 15;
    private int height = 15;
    private GenerationAlgorithm algorithm = GenerationAlgorithm.DFS;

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
    public GenerationAlgorithm getAlgorithm()                          { return algorithm; }
    public void                setAlgorithm(GenerationAlgorithm algo)  { this.algorithm = algo; }

    public void setCountdownThread(Thread t) { this.countdownThread = t; }

    /** @return true si le joueur a bien été ajouté */
    public synchronized boolean addPlayer(ClientHandler player) {
        if (players.size() >= MAX_PLAYERS || state != LobbyState.WAITING) return false;
        players.add(player);
        return true;
    }

    public synchronized void removePlayer(ClientHandler player) {
        players.remove(player);
        readyPlayers.remove(player);
        ackedPlayers.remove(player);
        if (state == LobbyState.STARTING) {
            cancelCountdown();
        }
    }

    /**
     * Gère la déconnexion d'un joueur : le tue s'il est en partie, puis le retire du salon.
     */
    public synchronized void handlePlayerDisconnect(ClientHandler player) {
        if (state == LobbyState.IN_GAME && gameSession != null) {
            gameSession.killPlayer(player);
        }
        removePlayer(player);
    }

    /**
     * Bascule l'état prêt/pas prêt du joueur.
     * @return true si le joueur est maintenant prêt, false s'il ne l'est plus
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

    /** @return true si tous les joueurs sont prêts (>= 1 si mode IA, >= 2 sinon) */
    public synchronized boolean allReady() {
        int minHumans = aiCount > 0 ? 1 : 2;
        return players.size() >= minHumans && readyPlayers.containsAll(players);
    }

    /**
     * Annule le countdown en cours : interrompt le thread, remet l'état à WAITING
     * et diffuse la mise à jour du salon.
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
     * Remet le salon à l'état WAITING après la fin d'une partie.
     * Vide les sets ready/acked, supprime la session et notifie les membres.
     */
    public synchronized void resetAfterGame() {
        readyPlayers.clear();
        ackedPlayers.clear();
        gameSession = null;
        state = LobbyState.WAITING;
        broadcast(buildUpdateMessage());
    }

    /** @return true si tous les ACK sont reçus */
    public synchronized boolean recordAck(ClientHandler player) {
        ackedPlayers.add(player);
        return ackedPlayers.containsAll(players);
    }

    /** Diffuse un message à tous les membres du salon. */
    public void broadcast(Message msg) {
        for (ClientHandler p : players) p.send(msg);
    }

    public synchronized LobbyUpdateMessage buildUpdateMessage() {
        String[]  pseudos = players.stream().map(ClientHandler::getPseudo).toArray(String[]::new);
        boolean[] ready   = new boolean[players.size()];
        for (int i = 0; i < players.size(); i++) {
            ready[i] = readyPlayers.contains(players.get(i));
        }
        return new LobbyUpdateMessage(id, pseudos, ready, MAX_PLAYERS);
    }
}
