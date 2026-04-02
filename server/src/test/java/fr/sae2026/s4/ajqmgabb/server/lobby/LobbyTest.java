package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.network.BombermanServer;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de la machine à états Lobby (WaitingState / StartingState / InGameState).
 *
 * Aucun réseau réel n'est utilisé : les ClientHandler sont des stubs
 * dont la méthode send() ne fait rien.
 */
class LobbyTest {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /**
     * Crée un lobby dont broadcast() est no-op (pas de serveur, pas de socket).
     */
    private static Lobby newLobby() {
        return new Lobby("test-id", "Test Lobby", null) {
            @Override
            public void broadcast(Message msg) { /* no-op */ }
        };
    }

    /**
     * Lobby avec un BombermanServer stub (aucun socket ouvert dans le constructeur).
     * Nécessaire pour les tests en InGameState, car InGameState.onEnter() appelle
     * lobby.getServer().broadcastLobbyList() — safe sur une liste de clients vide.
     */
    private static Lobby newLobbyWithServer() {
        BombermanServer serverStub = new BombermanServer(0);
        return new Lobby("test-srv", "Lobby With Server", serverStub) {
            @Override
            public void broadcast(Message msg) { /* no-op */ }
        };
    }

    /**
     * Stub ClientHandler : ne nécessite ni socket ni serveur.
     * send() est surchargée pour éviter tout I/O.
     */
    private static ClientHandler stub(String pseudo) {
        ClientHandler h = new ClientHandler(null, null) {
            @Override
            public synchronized void send(Message msg) { /* no-op */ }
        };
        h.setPseudo(pseudo);
        return h;
    }

    private Lobby lobby;

    @BeforeEach
    void setUp() {
        lobby = newLobby();
    }

    // -----------------------------------------------------------------------
    // État initial
    // -----------------------------------------------------------------------

    @Test
    void newLobbyIsInWaitingState() {
        assertTrue(lobby.isWaiting());
        assertFalse(lobby.isStarting());
        assertFalse(lobby.isInGame());
    }

    @Test
    void newLobbyHasNoPlayers() {
        assertEquals(0, lobby.getPlayerCount());
    }

    // -----------------------------------------------------------------------
    // addPlayer
    // -----------------------------------------------------------------------

    @Test
    void addPlayerSucceedsInWaitingState() {
        ClientHandler p = stub("Alice");
        assertTrue(lobby.addPlayer(p));
        assertEquals(1, lobby.getPlayerCount());
    }

    @Test
    void addPlayerFailsWhenFull() {
        for (int i = 0; i < Lobby.MAX_PLAYERS; i++) {
            assertTrue(lobby.addPlayer(stub("P" + i)));
        }
        assertFalse(lobby.addPlayer(stub("Extra")));
        assertEquals(Lobby.MAX_PLAYERS, lobby.getPlayerCount());
    }

    @Test
    void addMultiplePlayersBelowMax() {
        lobby.addPlayer(stub("A"));
        lobby.addPlayer(stub("B"));
        lobby.addPlayer(stub("C"));
        assertEquals(3, lobby.getPlayerCount());
    }

    // -----------------------------------------------------------------------
    // removePlayer
    // -----------------------------------------------------------------------

    @Test
    void removePlayerReducesCount() {
        ClientHandler p = stub("Alice");
        lobby.addPlayer(p);
        lobby.removePlayer(p);
        assertEquals(0, lobby.getPlayerCount());
    }

    @Test
    void removePlayerAlsoRemovesFromReady() {
        ClientHandler p = stub("Alice");
        lobby.addPlayer(p);
        lobby.addPlayer(stub("Bob"));
        lobby.toggleReady(p);
        assertTrue(lobby.isReady(p));
        lobby.removePlayer(p);
        assertFalse(lobby.isReady(p));
    }

    // -----------------------------------------------------------------------
    // toggleReady — sans déclencher StartingState
    // -----------------------------------------------------------------------

    @Test
    void singlePlayerReadyDoesNotTransitionWithoutAI() {
        ClientHandler p = stub("Solo");
        lobby.addPlayer(p);
        lobby.toggleReady(p);
        // 1 humain, 0 IA → allReady() faux (min 2 humains requis)
        assertTrue(lobby.isWaiting());
        assertTrue(lobby.isReady(p));
    }

    @Test
    void toggleReadyTogglesOffWhenAlreadyReady() {
        ClientHandler p = stub("Alice");
        lobby.addPlayer(p);
        lobby.toggleReady(p); // prêt
        assertTrue(lobby.isReady(p));
        lobby.toggleReady(p); // pas prêt
        assertFalse(lobby.isReady(p));
    }

    @Test
    void singlePlayerWithAITransitionsToStarting() {
        // Avec 1 IA, minHumans = 1 → allReady() vrai dès qu'1 humain est prêt
        lobby.setAiCount(1);
        ClientHandler p = stub("Human");
        lobby.addPlayer(p);
        lobby.toggleReady(p);

        assertTrue(lobby.isStarting());

        // Annuler le countdown pour éviter un thread daemon qui dure 10s
        lobby.toggleReady(p);   // déprêt → retour WAITING
        assertTrue(lobby.isWaiting());
    }

    @Test
    void twoPLayersBothReadyTransitionToStarting() {
        ClientHandler p1 = stub("Alice");
        ClientHandler p2 = stub("Bob");
        lobby.addPlayer(p1);
        lobby.addPlayer(p2);
        lobby.toggleReady(p1);
        lobby.toggleReady(p2); // tous prêts → STARTING

        assertTrue(lobby.isStarting());

        // Annuler le countdown (transitions STARTING → WAITING)
        lobby.toggleReady(p1);
        assertTrue(lobby.isWaiting());
    }

    // -----------------------------------------------------------------------
    // handlePlayerDisconnect
    // -----------------------------------------------------------------------

    @Test
    void handlePlayerDisconnectRemovesPlayer() {
        ClientHandler p = stub("Disconnected");
        lobby.addPlayer(p);
        lobby.handlePlayerDisconnect(p);
        assertEquals(0, lobby.getPlayerCount());
    }

    @Test
    void handlePlayerDisconnectDuringWaitingRemovesFromReady() {
        ClientHandler p1 = stub("Alice");
        ClientHandler p2 = stub("Bob");
        lobby.addPlayer(p1);
        lobby.addPlayer(p2);
        lobby.toggleReady(p1);
        lobby.handlePlayerDisconnect(p1);
        assertFalse(lobby.isReady(p1));
        assertEquals(1, lobby.getPlayerCount());
    }

    // -----------------------------------------------------------------------
    // buildUpdateMessage
    // -----------------------------------------------------------------------

    @Test
    void buildUpdateMessageReflectsPlayerCount() {
        lobby.addPlayer(stub("A"));
        lobby.addPlayer(stub("B"));
        var msg = lobby.buildUpdateMessage();
        assertEquals(2, msg.getPlayerPseudos().length);
    }

    @Test
    void buildUpdateMessageReflectsReadyStates() {
        ClientHandler p1 = stub("A");
        ClientHandler p2 = stub("B");
        lobby.addPlayer(p1);
        lobby.addPlayer(p2);
        lobby.toggleReady(p1); // p1 prêt, p2 pas prêt
        var msg = lobby.buildUpdateMessage();
        boolean[] ready = msg.getReadyFlags();
        assertEquals(2, ready.length);
        // p1 est à l'index 0 (ordre d'ajout)
        assertTrue(ready[0]);
        assertFalse(ready[1]);
    }

    // -----------------------------------------------------------------------
    // Propriétés de configuration
    // -----------------------------------------------------------------------

    @Test
    void defaultConfigurationValues() {
        assertEquals(0,  lobby.getAiCount());
        assertEquals(15, lobby.getWidth());
        assertEquals(15, lobby.getHeight());
    }

    @Test
    void settersUpdateConfiguration() {
        lobby.setAiCount(2);
        lobby.setWidth(11);
        lobby.setHeight(11);
        assertEquals(2,  lobby.getAiCount());
        assertEquals(11, lobby.getWidth());
        assertEquals(11, lobby.getHeight());
    }

    // -----------------------------------------------------------------------
    // LobbyState — méthodes par défaut (non-surchargées par certains états)
    // -----------------------------------------------------------------------

    /** LobbyState.onAddPlayer() par défaut → return false (InGameState n'override pas). */
    @Test
    void addPlayerInGameStateReturnsFalse() {
        Lobby l = newLobbyWithServer();
        l.transitionTo(new InGameState(l));
        assertTrue(l.isInGame());
        assertFalse(l.addPlayer(stub("X")));
    }

    /** LobbyState.onToggleReady() par défaut → aucune exception, aucun changement d'état. */
    @Test
    void toggleReadyInGameStateCoversDefaultOnToggleReady() {
        Lobby l = newLobbyWithServer();
        l.transitionTo(new InGameState(l));
        assertDoesNotThrow(() -> l.toggleReady(stub("Y")));
        assertTrue(l.isInGame());
    }

    /** LobbyState.onAck() par défaut → no-op (WaitingState n'override pas onAck). */
    @Test
    void recordAckInWaitingStateIsNoOp() {
        ClientHandler h = stub("A");
        lobby.addPlayer(h);
        assertDoesNotThrow(() -> lobby.recordAck(h));
        assertTrue(lobby.isWaiting());
    }

    /**
     * Lobby.broadcast() réel (non surchargé) avec un joueur dans la liste :
     * couvre la boucle for-each dans broadcast().
     */
    @Test
    void realBroadcastIteratesOverPlayers() {
        // Lobby SANS override de broadcast() pour couvrir l'implémentation réelle
        BombermanServer server = new BombermanServer(0);
        Lobby l = new Lobby("bcast-id", "Broadcast Test", server);
        ClientHandler h = new ClientHandler(null, server) {
            @Override public synchronized void send(fr.sae2026.s4.ajqmgabb.common.network.Message msg) {}
        };
        h.setPseudo("Alice");
        l.addPlayer(h);
        // broadcast() réel appelle h.send() → notre stub no-op → pas de crash
        assertDoesNotThrow(() -> l.broadcast(l.buildUpdateMessage()));
    }

    /** LobbyState.onGameEnd() par défaut → no-op (WaitingState n'override pas onGameEnd). */
    @Test
    void onGameEndInWaitingStateIsNoOp() {
        assertDoesNotThrow(() -> lobby.onGameEnd());
        assertTrue(lobby.isWaiting());
    }

    // -----------------------------------------------------------------------
    // InGameState — couverture de onGameEnd() et onPlayerRemoved()
    // -----------------------------------------------------------------------

    /** InGameState.onGameEnd() → clearReadyAndAcked + transitionTo(WaitingState). */
    @Test
    void onGameEndInGameStateTransitionsToWaiting() {
        Lobby l = newLobbyWithServer();
        l.transitionTo(new InGameState(l));
        assertTrue(l.isInGame());
        // InGameState.onGameEnd() appelle server.broadcastLobbyList() — safe
        l.onGameEnd();
        assertTrue(l.isWaiting());
    }

    /** InGameState.onPlayerRemoved() → corps vide, aucune exception. */
    @Test
    void removePlayerInGameStateCallsNoOpHook() {
        Lobby l = newLobbyWithServer();
        l.transitionTo(new InGameState(l));
        // removePlayer appelle players.remove + ackedPlayers.remove + state.onPlayerRemoved()
        // onPlayerRemoved() dans InGameState est un corps vide commenté
        assertDoesNotThrow(() -> l.removePlayer(stub("Z")));
        assertTrue(l.isInGame());
    }

    /**
     * État personnalisé qui ne surcharge PAS onPlayerRemoved() →
     * déclenche LobbyState.onPlayerRemoved() par défaut (corps vide).
     * Couvre l'instruction manquante dans LobbyState.
     */
    @Test
    void defaultOnPlayerRemovedIsNoOp() {
        Lobby l = newLobby();
        l.transitionTo(new LobbyState(l) {
            @Override public String label() { return "CUSTOM"; }
        });
        assertDoesNotThrow(() -> l.removePlayer(stub("Ghost")));
    }

    /**
     * handlePlayerDisconnect() en InGameState avec gameSession == null :
     * la branche if est false → couvre uniquement removePlayer().
     */
    @Test
    void handlePlayerDisconnectInGameStateNullSessionJustRemoves() {
        Lobby l = newLobbyWithServer();
        l.transitionTo(new InGameState(l)); // gameSession == null
        ClientHandler handler = stub("Leaving");
        // condition : state instanceof InGameState (true) && gameSession != null (false) → false
        assertDoesNotThrow(() -> l.handlePlayerDisconnect(handler));
        assertTrue(l.isInGame());
    }

    /**
     * handlePlayerDisconnect() quand state == InGameState et gameSession != null →
     * couvre la branche true de la condition dans Lobby.
     */
    @Test
    void handlePlayerDisconnectInGameStateCallsKillPlayer() {
        Lobby l = newLobbyWithServer();
        l.transitionTo(new InGameState(l)); // gameSession null → session.start() non appelé

        Maze maze = new Maze(5, 5);
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        maze.getCell(2, 2).setType(CellType.FLOOR);
        Player p = new Player(1, 2, 2);
        GameSession session = new GameSession(l, maze, List.of(p), new HashMap<>());
        l.setGameSession(session); // gameSession != null

        ClientHandler handler = stub("Disconnect");
        // state instanceof InGameState && gameSession != null → gameSession.killPlayer(handler)
        assertDoesNotThrow(() -> l.handlePlayerDisconnect(handler));
        assertTrue(l.isInGame());
    }

    // -----------------------------------------------------------------------
    // StartingState.onAck() — allAcked() = true → transition vers InGameState
    // -----------------------------------------------------------------------

    /**
     * Un seul humain + 1 IA (minHumans=1). Après son ACK, allAcked() = true
     * → StartingState.onAck() déclenche transitionTo(InGameState).
     */
    @Test
    void recordAckAllPlayersInStartingStateTransitionsToInGame() {
        Lobby l = newLobbyWithServer();
        l.setAiCount(1); // 1 IA → 1 humain suffit
        ClientHandler p = stub("Human");
        l.addPlayer(p);
        l.toggleReady(p); // → StartingState (thread daemon démarré, 10 s)
        assertTrue(l.isStarting());

        l.recordAck(p); // StartingState.onAck → addToAcked → allAcked=true → InGameState
        // InGameState.onEnter() appelle server.broadcastLobbyList() — safe
        assertTrue(l.isInGame());
    }

    /**
     * Deux humains dans StartingState. Seul p1 a ACKé → allAcked() = false
     * → on reste en StartingState. Puis annulation du countdown.
     */
    @Test
    void recordAckPartialPlayersInStartingStateStaysStarting() {
        Lobby l = newLobbyWithServer();
        ClientHandler p1 = stub("Alice");
        ClientHandler p2 = stub("Bob");
        l.addPlayer(p1);
        l.addPlayer(p2);
        l.toggleReady(p1);
        l.toggleReady(p2); // tous prêts → StartingState
        assertTrue(l.isStarting());

        l.recordAck(p1); // 1/2 ACKed → allAcked = false → toujours StartingState
        assertTrue(l.isStarting());

        // Annuler pour ne pas laisser le thread countdown s'exécuter après le test
        l.toggleReady(p1); // StartingState.onToggleReady → WaitingState
        assertTrue(l.isWaiting());
    }

    // -----------------------------------------------------------------------
    // InGameState.onEnter() — branche session != null → session.start()
    // -----------------------------------------------------------------------

    /**
     * Quand gameSession est non-null avant transitionTo(InGameState),
     * InGameState.onEnter() appelle session.start().
     * On utilise un joueur mort (hp=0) pour que la partie se termine immédiatement.
     */
    @org.junit.jupiter.api.Test
    @org.junit.jupiter.api.Timeout(5)
    void transitionToInGameStateWithSessionStartsIt() throws InterruptedException {
        Lobby l = newLobbyWithServer();

        Maze maze = new Maze(5, 5);
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        maze.getCell(2, 2).setType(CellType.FLOOR);

        // hp=0 → joueur immédiatement mort → isGameOver() = true dès le 1er tick
        Player p = new Player(1, 2, 2, 0, 1, 1, 1000L);
        GameSession session = new GameSession(l, maze, List.of(p), new HashMap<>());

        l.setGameSession(session);                   // gameSession != null
        l.transitionTo(new InGameState(l));          // → session.start() appelé

        session.join(4_000);                         // attendre la fin de la partie

        assertFalse(session.isAlive(), "La GameSession doit être terminée");
        assertTrue(l.isWaiting(),  "Le lobby doit être revenu en WAITING après fin de partie");
    }
}
