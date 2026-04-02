package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.network.BombermanServer;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de StartingState axés sur sendGameInit() et startAckTimeout(),
 * inaccessibles autrement qu'en attendant 10 s de countdown.
 * On appelle ces méthodes privées directement via réflexion.
 */
class StartingStateTest {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static Lobby newLobbyWithServer() {
        BombermanServer server = new BombermanServer(0);
        return new Lobby("test-sst", "Starting State Test", server) {
            @Override public void broadcast(Message msg) { /* no-op */ }
        };
    }

    private static ClientHandler stub(BombermanServer server, String pseudo, int clientId) {
        ClientHandler h = new ClientHandler(null, server) {
            @Override public synchronized void send(Message msg) { /* no-op */ }
        };
        h.setPseudo(pseudo);
        h.setClientId(clientId);
        return h;
    }

    private static void invokeSendGameInit(StartingState state) throws Exception {
        Method m = StartingState.class.getDeclaredMethod("sendGameInit");
        m.setAccessible(true);
        try {
            m.invoke(state);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            throw (cause instanceof Exception ex) ? ex : new RuntimeException(cause);
        }
    }

    // -----------------------------------------------------------------------
    // sendGameInit() — 1 humain + 1 IA
    // Couvre : génération labyrinthe, création joueurs humains + IA,
    //          AIPlayer avec stratégies, GameSession créée + positionnée sur lobby.
    // -----------------------------------------------------------------------

    @Test
    void sendGameInitWithHumanAndAiBuildsGameSession() throws Exception {
        Lobby lobby = newLobbyWithServer();
        BombermanServer server = lobby.getServer();

        ClientHandler h = stub(server, "Alice", 1);
        lobby.addPlayer(h);
        lobby.setAiCount(1); // 1 IA → couvre le bloc IA dans sendGameInit()

        StartingState state = new StartingState(lobby);
        invokeSendGameInit(state);

        assertNotNull(lobby.getGameSession(),
                "sendGameInit() doit avoir créé et positionné une GameSession sur le lobby");
    }

    // -----------------------------------------------------------------------
    // sendGameInit() — 2 humains, 0 IA
    // Couvre : chemin sans IA (aiInfos de taille 0, Arrays.copyOf sans IA).
    // -----------------------------------------------------------------------

    @Test
    void sendGameInitWithTwoHumansNoAiBuildsGameSession() throws Exception {
        Lobby lobby = newLobbyWithServer();
        BombermanServer server = lobby.getServer();

        lobby.addPlayer(stub(server, "Alice", 1));
        lobby.addPlayer(stub(server, "Bob",   2));
        // aiCount = 0 par défaut

        StartingState state = new StartingState(lobby);
        invokeSendGameInit(state);

        assertNotNull(lobby.getGameSession());
    }

    // -----------------------------------------------------------------------
    // sendGameInit() — 0 humains (slot vide), 2 IA
    // Couvre : chemin handlers.size()==0, tableau infos[] vide.
    // -----------------------------------------------------------------------

    @Test
    void sendGameInitWithOnlyAiCoversEmptyHumanList() throws Exception {
        Lobby lobby = newLobbyWithServer();
        lobby.setAiCount(2);
        // Pas de joueur humain

        StartingState state = new StartingState(lobby);
        invokeSendGameInit(state);

        assertNotNull(lobby.getGameSession());
    }

    // -----------------------------------------------------------------------
    // startAckTimeout() — interruption rapide → catch InterruptedException
    // Couvre : creation thread + return dans le catch.
    // -----------------------------------------------------------------------

    @Test
    void startAckTimeoutInterruptCoversCatchBranch() throws Exception {
        Lobby lobby = newLobbyWithServer();
        StartingState state = new StartingState(lobby);

        Method m = StartingState.class.getDeclaredMethod("startAckTimeout");
        m.setAccessible(true);
        m.invoke(state);

        // Interrompre le thread "ack-timeout-xxx" pour déclencher le catch
        Thread[] threads = new Thread[Thread.activeCount() + 20];
        int count = Thread.enumerate(threads);
        for (int i = 0; i < count; i++) {
            if (threads[i] != null && threads[i].getName().startsWith("ack-timeout-")) {
                threads[i].interrupt();
                threads[i].join(1_000);
                break;
            }
        }
        // Pas de crash attendu
    }
}
