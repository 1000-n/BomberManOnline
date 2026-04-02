package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.network.BombermanServer;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Représente un salon d'attente ou une partie en cours.
 *
 * La logique propre à chaque phase est déléguée à l'état courant ({@link LobbyState}).
 * Thread-safe : toutes les méthodes sensibles sont synchronisées.
 */
public class Lobby {

    public static final int MAX_PLAYERS = 4;

    private final String           id;
    private final String           name;
    private final BombermanServer  server;

    // Collections partagées — accès contrôlé par les méthodes synchronized de Lobby
    final List<ClientHandler> players      = new CopyOnWriteArrayList<>();
    final Set<ClientHandler>  readyPlayers = Collections.synchronizedSet(new HashSet<>());
    final Set<ClientHandler>  ackedPlayers = Collections.synchronizedSet(new HashSet<>());

    // Configuration du salon
    private int                aiCount   = 0;
    private int                width     = 15;
    private int                height    = 15;
    private GenerationAlgorithm algorithm = GenerationAlgorithm.DFS;

    private volatile GameSession gameSession;
    private LobbyState           state;

    public Lobby(String id, String name, BombermanServer server) {
        this.id     = id;
        this.name   = name;
        this.server = server;
        this.state  = new WaitingState(this);
    }

    // -----------------------------------------------------------------------
    // Délégation aux états
    // -----------------------------------------------------------------------

    /** Tente d'ajouter un joueur au salon. @return true si accepté. */
    public synchronized boolean addPlayer(ClientHandler player) {
        return state.onAddPlayer(player);
    }

    /** Retire un joueur du salon, quelle que soit la phase. */
    public synchronized void removePlayer(ClientHandler player) {
        players.remove(player);
        ackedPlayers.remove(player);
        state.onPlayerRemoved(player);
    }

    /**
     * Gère la déconnexion d'un joueur : le tue s'il est en partie, puis le retire du salon.
     */
    public synchronized void handlePlayerDisconnect(ClientHandler player) {
        if (state instanceof InGameState && gameSession != null) {
            gameSession.killPlayer(player);
        }
        removePlayer(player);
    }

    /**
     * Bascule l'état prêt d'un joueur.
     * Si tous sont prêts, déclenche automatiquement le countdown (via WaitingState).
     * Si un joueur se déprête pendant le countdown, l'annule (via StartingState).
     */
    public synchronized void toggleReady(ClientHandler player) {
        LobbyState before = this.state;
        this.state.onToggleReady(player);
        // Si une transition a eu lieu, transitionTo() a déjà diffusé la mise à jour.
        // Sinon on diffuse le changement de prêt.
        if (this.state == before) {
            broadcast(buildUpdateMessage());
        }
    }

    /** Enregistre un ACK. La transition IN_GAME est gérée par StartingState. */
    public synchronized void recordAck(ClientHandler player) {
        state.onAck(player);
    }

    /** Appelé par GameSession en fin de partie. */
    public synchronized void onGameEnd() {
        state.onGameEnd();
    }

    /**
     * Effectue la transition vers un nouvel état :
     * met à jour l'état, appelle son hook {@code onEnter()}, puis diffuse la mise à jour.
     * Package-private : appelé uniquement par les classes d'état.
     */
    synchronized void transitionTo(LobbyState newState) {
        Logger.getInstance().info(
                "Salon « " + name + " » : " + state.label() + " → " + newState.label());
        this.state = newState;
        newState.onEnter();
        broadcast(buildUpdateMessage());
    }

    // -----------------------------------------------------------------------
    // Utilitaires package-private — accès réservé aux classes d'état
    // -----------------------------------------------------------------------

    void addToReady(ClientHandler p)     { readyPlayers.add(p); }
    void removeFromReady(ClientHandler p){ readyPlayers.remove(p); }
    boolean isReady(ClientHandler p)     { return readyPlayers.contains(p); }
    void addToAcked(ClientHandler p)     { ackedPlayers.add(p); }
    void removeFromAcked(ClientHandler p){ ackedPlayers.remove(p); }
    boolean allAcked()                   { return ackedPlayers.containsAll(players); }
    void clearReadyAndAcked()            { readyPlayers.clear(); ackedPlayers.clear(); }

    /** @return true si >= 1 joueur humain (mode IA) ou >= 2 joueurs, et tous prêts. */
    boolean allReady() {
        int minHumans = aiCount > 0 ? 1 : 2;
        return players.size() >= minHumans && readyPlayers.containsAll(players);
    }

    // -----------------------------------------------------------------------
    // API publique — lecture
    // -----------------------------------------------------------------------

    public String           getId()          { return id; }
    public String           getName()        { return name; }
    public BombermanServer  getServer()      { return server; }
    public int              getPlayerCount() { return players.size(); }
    public int              getMaxPlayers()  { return MAX_PLAYERS; }
    public LobbyState       getState()       { return state; }
    public List<ClientHandler> getPlayers()  { return players; }
    public GameSession      getGameSession() { return gameSession; }
    public int              getAiCount()     { return aiCount; }
    public int              getWidth()       { return width; }
    public int              getHeight()      { return height; }
    public GenerationAlgorithm getAlgorithm(){ return algorithm; }

    public boolean isInGame()   { return state instanceof InGameState; }
    public boolean isWaiting()  { return state instanceof WaitingState; }
    public boolean isStarting() { return state instanceof StartingState; }

    // -----------------------------------------------------------------------
    // API publique — écriture
    // -----------------------------------------------------------------------

    public void setGameSession(GameSession gs) { this.gameSession = gs; }
    public void setAiCount(int count)          { this.aiCount = count; }
    public void setWidth(int w)                { this.width = w; }
    public void setHeight(int h)               { this.height = h; }
    public void setAlgorithm(GenerationAlgorithm a) { this.algorithm = a; }

    // -----------------------------------------------------------------------
    // Diffusion
    // -----------------------------------------------------------------------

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
