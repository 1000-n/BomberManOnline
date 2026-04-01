package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
}
