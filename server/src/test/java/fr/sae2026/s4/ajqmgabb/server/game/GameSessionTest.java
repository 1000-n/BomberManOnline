package fr.sae2026.s4.ajqmgabb.server.game;

import fr.sae2026.s4.ajqmgabb.common.model.ai.AggressiveStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.MixedStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.SurvivalStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.GameOverMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.network.UdpGameBroadcaster;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests d'intégration de la boucle de jeu GameSession.
 *
 * Stratégie pour des tests déterministes et rapides :
 *   - Couloir horizontal (9×5) — une seule direction possible : LEFT ou RIGHT.
 *   - Portée de bombe = 5 (couvre tout le couloir) → fuite impossible → mort garantie.
 *   - HP = 1 → un seul coup de bombe suffit à éliminer.
 *   - Fusible 3 s + recharge 300 ms → la partie se termine en ~4–5 s.
 */
class GameSessionTest {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /**
     * Couloir horizontal 9×5, accessible de x=1 à x=7, y=2.
     * Portée 5 = tout le couloir : pas d'échappatoire possible.
     */
    private static Maze corridorMaze() {
        Maze maze = new Maze(9, 5);
        for (int x = 0; x < 9; x++)
            for (int y = 0; y < 5; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        for (int x = 1; x < 8; x++)
            maze.getCell(x, 2).setType(CellType.FLOOR);
        return maze;
    }

    /**
     * Joueur positionné dans le couloir.
     * hp=1, 3 bombes disponibles, range=5 (couvre tout le couloir), recharge rapide.
     */
    private static Player corridorPlayer(int id, int x) {
        return new Player(id, x, 2, 1, 3, 5, 300L);
    }

    /**
     * Lobby stub : broadcast() capture les messages ; onGameEnd() est une no-op.
     */
    private static Lobby stubLobby(String id,
                                   AtomicReference<GameOverMessage> gameOverSlot,
                                   AtomicInteger tickCounter) {
        return new Lobby(id, "Test-" + id, null) {
            @Override
            public void broadcast(Message msg) {
                if (msg.getType() == MessageType.GAME_OVER)
                    gameOverSlot.set((GameOverMessage) msg);
                if (msg.getType() == MessageType.GAME_STATE && tickCounter != null)
                    tickCounter.incrementAndGet();
            }

            @Override
            public synchronized void onGameEnd() {
                // no-op — évite l'appel à server.broadcastLobbyList()
            }
        };
    }

    // -----------------------------------------------------------------------
    // La partie se termine et diffuse GAME_OVER
    // -----------------------------------------------------------------------

    @Test
    @Timeout(15)
    void gameEndsAndBroadcastsGameOverMessage() throws InterruptedException {
        Maze maze = corridorMaze();
        Player p1 = corridorPlayer(1, 1);
        Player p2 = corridorPlayer(2, 7);

        AIPlayer ai1 = new AIPlayer(new AggressiveStrategy(), p1);
        AIPlayer ai2 = new AIPlayer(new AggressiveStrategy(), p2);

        AtomicReference<GameOverMessage> gameOver = new AtomicReference<>();
        Lobby lobby = stubLobby("gst-1", gameOver, null);

        GameSession session = new GameSession(
                lobby, maze, List.of(p1, p2), new HashMap<>(), List.of(ai1, ai2));
        session.start();
        session.join(13_000);

        assertFalse(session.isAlive(), "Le thread GameSession doit s'être terminé");
        assertNotNull(gameOver.get(), "Un message GAME_OVER doit avoir été diffusé");
    }

    // -----------------------------------------------------------------------
    // Le vainqueur est un joueur connu (ou -1 pour égalité)
    // -----------------------------------------------------------------------

    @Test
    @Timeout(15)
    void winnerIdIsValidPlayerOrDraw() throws InterruptedException {
        Maze maze = corridorMaze();
        Player p1 = corridorPlayer(1, 1);
        Player p2 = corridorPlayer(2, 7);

        AIPlayer ai1 = new AIPlayer(new AggressiveStrategy(), p1);
        AIPlayer ai2 = new AIPlayer(new AggressiveStrategy(), p2);

        AtomicReference<GameOverMessage> gameOver = new AtomicReference<>();
        Lobby lobby = stubLobby("gst-2", gameOver, null);

        GameSession session = new GameSession(
                lobby, maze, List.of(p1, p2), new HashMap<>(), List.of(ai1, ai2));
        session.start();
        session.join(13_000);

        GameOverMessage msg = gameOver.get();
        assertNotNull(msg);
        Set<Integer> validIds = Set.of(-1, 1, 2);
        assertTrue(validIds.contains(msg.getWinnerId()),
                "winnerId doit être 1, 2 ou -1 (match nul), reçu : " + msg.getWinnerId());
    }

    // -----------------------------------------------------------------------
    // La boucle produit des ticks (≥ 1 GAME_STATE diffusé)
    // -----------------------------------------------------------------------

    @Test
    @Timeout(15)
    void gameLoopProducesAtLeastOneTick() throws InterruptedException {
        Maze maze = corridorMaze();
        Player p1 = corridorPlayer(1, 1);
        Player p2 = corridorPlayer(2, 7);

        AIPlayer ai1 = new AIPlayer(new AggressiveStrategy(), p1);
        AIPlayer ai2 = new AIPlayer(new AggressiveStrategy(), p2);

        AtomicInteger ticks = new AtomicInteger(0);
        AtomicReference<GameOverMessage> gameOver = new AtomicReference<>();
        Lobby lobby = stubLobby("gst-3", gameOver, ticks);

        GameSession session = new GameSession(
                lobby, maze, List.of(p1, p2), new HashMap<>(), List.of(ai1, ai2));
        session.start();
        session.join(13_000);

        assertTrue(ticks.get() >= 1,
                "La boucle doit produire au moins 1 tick GAME_STATE, reçus : " + ticks.get());
    }

    // -----------------------------------------------------------------------
    // enqueueMove et enqueueBombPlace ne crashent pas
    // -----------------------------------------------------------------------

    @Test
    @Timeout(15)
    void enqueueMovesDoesNotCrash() throws InterruptedException {
        // Couloir : IA + quelques inputs manuels injectés en parallèle
        Maze maze = corridorMaze();
        Player p1 = corridorPlayer(1, 1);
        Player p2 = corridorPlayer(2, 7);

        AIPlayer ai1 = new AIPlayer(new AggressiveStrategy(), p1);
        AIPlayer ai2 = new AIPlayer(new AggressiveStrategy(), p2);

        AtomicReference<GameOverMessage> gameOver = new AtomicReference<>();
        Lobby lobby = stubLobby("gst-4", gameOver, null);

        GameSession session = new GameSession(
                lobby, maze, List.of(p1, p2), new HashMap<>(), List.of(ai1, ai2));
        session.start();

        // Injecter des inputs manuels — ne doit pas crasher
        for (int i = 0; i < 5; i++) {
            session.enqueueMove(1, Direction.RIGHT);
            session.enqueueMove(2, Direction.LEFT);
            Thread.sleep(10);
        }
        session.enqueueBombPlace(1);
        session.enqueueBombPlace(2);

        session.join(13_000);

        assertFalse(session.isAlive());
        assertNotNull(gameOver.get());
    }

    // -----------------------------------------------------------------------
    // Partie sans IA (humains seuls) : setHp(0) direct déclenche la fin
    // -----------------------------------------------------------------------

    @Test
    @Timeout(10)
    void directHpZeroEndsGame() throws InterruptedException {
        Maze maze = corridorMaze();
        // 3 HP (pas d'IA → personne ne place de bombes naturellement)
        Player p1 = new Player(1, 1, 2, 3, 3, 2, 500L);
        Player p2 = new Player(2, 7, 2, 3, 3, 2, 500L);

        AtomicReference<GameOverMessage> gameOver = new AtomicReference<>();
        Lobby lobby = stubLobby("gst-5", gameOver, null);

        GameSession session = new GameSession(
                lobby, maze, List.of(p1, p2), new HashMap<>());
        session.start();

        // Attendre un tick, puis tuer p1 directement
        Thread.sleep(100);
        p1.setHp(0);

        session.join(9_000);

        assertFalse(session.isAlive());
        assertNotNull(gameOver.get());
        // p2 (id=2) doit être le vainqueur
        assertEquals(2, gameOver.get().getWinnerId());
    }

    // -----------------------------------------------------------------------
    // GameSession avec UdpGameBroadcaster (socket non démarré → null)
    // Couvre : if (udpBroadcaster != null) true branch + broadcast() early-return
    // -----------------------------------------------------------------------

    @Test
    @Timeout(15)
    void gameSessionWithUdpBroadcasterNullSocketDoesNotCrash() throws InterruptedException {
        Maze maze = corridorMaze();
        Player p1 = corridorPlayer(1, 1);
        Player p2 = corridorPlayer(2, 7);
        AIPlayer ai1 = new AIPlayer(new AggressiveStrategy(), p1);
        AIPlayer ai2 = new AIPlayer(new AggressiveStrategy(), p2);
        AtomicReference<GameOverMessage> gameOver = new AtomicReference<>();
        Lobby lobby = stubLobby("gst-udp", gameOver, null);

        // UdpGameBroadcaster(0) : socket non démarré → socket == null → broadcast() est no-op
        UdpGameBroadcaster udp = new UdpGameBroadcaster(0);
        GameSession session = new GameSession(
                lobby, maze, List.of(p1, p2), new HashMap<>(), List.of(ai1, ai2), udp);
        session.start();
        session.join(13_000);

        assertFalse(session.isAlive());
        assertNotNull(gameOver.get());
    }

    // -----------------------------------------------------------------------
    // 3 IA (Aggressive, Survival, Mixed) — le couloir force la convergence
    // -----------------------------------------------------------------------

    @Test
    @Timeout(20)
    void threeAiPlayersEndGame() throws InterruptedException {
        // Couloir plus long pour loger 3 joueurs + déplacements
        Maze maze = new Maze(13, 5);
        for (int x = 0; x < 13; x++)
            for (int y = 0; y < 5; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        for (int x = 1; x < 12; x++)
            maze.getCell(x, 2).setType(CellType.FLOOR);

        // hp=1, range=7 (> demi-longueur du couloir) → aucune fuite possible
        Player p1 = new Player(1,  1, 2, 1, 3, 7, 300L);
        Player p2 = new Player(2,  6, 2, 1, 3, 7, 300L);
        Player p3 = new Player(3, 11, 2, 1, 3, 7, 300L);

        AIPlayer ai1 = new AIPlayer(new AggressiveStrategy(), p1);
        AIPlayer ai2 = new AIPlayer(new SurvivalStrategy(),   p2);
        AIPlayer ai3 = new AIPlayer(new MixedStrategy(),      p3);

        AtomicReference<GameOverMessage> gameOver = new AtomicReference<>();
        Lobby lobby = stubLobby("gst-6", gameOver, null);

        GameSession session = new GameSession(
                lobby, maze, List.of(p1, p2, p3), new HashMap<>(), List.of(ai1, ai2, ai3));
        session.start();
        session.join(18_000);

        assertFalse(session.isAlive(), "Le thread doit se terminer");
        assertNotNull(gameOver.get(), "GAME_OVER doit être diffusé");
        Set<Integer> valid = Set.of(-1, 1, 2, 3);
        assertTrue(valid.contains(gameOver.get().getWinnerId()));
    }

    // -----------------------------------------------------------------------
    // killPlayer — handler mappé dans clientById → setHp(0)
    // -----------------------------------------------------------------------

    @Test
    void killPlayerSetsPlayerHpToZero() {
        Maze maze = corridorMaze();
        Player p1 = corridorPlayer(1, 1);
        Player p2 = corridorPlayer(2, 7);

        Lobby lobby = stubLobby("gst-kp1", new AtomicReference<>(), null);

        // p1 est un joueur humain mappé dans clientById
        ClientHandler handler = new ClientHandler(null, null) {
            @Override public synchronized void send(Message msg) {}
        };
        handler.setPseudo("Human1");
        Map<Integer, ClientHandler> clientById = new HashMap<>();
        clientById.put(1, handler); // clé = p1.getId()

        GameSession session = new GameSession(lobby, maze, List.of(p1, p2), clientById);
        // Session non démarrée — killPlayer() modifie l'état du joueur sans I/O

        assertTrue(p1.isAlive());
        session.killPlayer(handler); // → p1.setHp(0)
        assertFalse(p1.isAlive(), "p1 doit être mort après killPlayer");
    }

    @Test
    void killPlayerWithUnknownHandlerIsNoOp() {
        Maze maze = corridorMaze();
        Player p1 = corridorPlayer(1, 1);

        Lobby lobby = stubLobby("gst-kp2", new AtomicReference<>(), null);
        GameSession session = new GameSession(lobby, maze, List.of(p1), new HashMap<>());

        ClientHandler unknown = new ClientHandler(null, null) {
            @Override public synchronized void send(Message msg) {}
        };

        assertTrue(p1.isAlive());
        session.killPlayer(unknown); // handler absent de clientById → no-op
        assertTrue(p1.isAlive(), "p1 doit rester vivant (handler inconnu)");
    }

    // -----------------------------------------------------------------------
    // clientPseudo — vainqueur dans clientById → getPseudo()
    // -----------------------------------------------------------------------

    @Test
    @Timeout(10)
    void humanWinnerUsesClientHandlerPseudo() throws InterruptedException {
        Maze maze = corridorMaze();
        // hp=3 pour éviter une mort accidentelle par bombe avant le kill manuel
        Player p1 = new Player(1, 1, 2, 3, 3, 2, 500L);
        Player p2 = new Player(2, 7, 2, 3, 3, 2, 500L);

        AtomicReference<GameOverMessage> gameOver = new AtomicReference<>();
        Lobby lobby = stubLobby("gst-pseudo", gameOver, null);

        // p2 est un joueur humain → clientPseudo(p2.id) = ch.getPseudo()
        ClientHandler handler2 = new ClientHandler(null, null) {
            @Override public synchronized void send(Message msg) {}
        };
        handler2.setPseudo("HumanWinner");
        Map<Integer, ClientHandler> clientById = new HashMap<>();
        clientById.put(2, handler2);

        GameSession session = new GameSession(lobby, maze, List.of(p1, p2), clientById);
        session.start();

        Thread.sleep(100);
        p1.setHp(0); // → p2 (humain) gagne → endGame → clientPseudo(2) → ch.getPseudo()

        session.join(9_000);

        assertFalse(session.isAlive());
        assertNotNull(gameOver.get());
        assertEquals(2, gameOver.get().getWinnerId());
    }
}
