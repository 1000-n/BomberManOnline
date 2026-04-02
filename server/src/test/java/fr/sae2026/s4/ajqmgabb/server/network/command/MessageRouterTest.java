package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.*;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.BombermanServer;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires du MessageRouter et de chaque MessageCommand.
 *
 * Stratégie : stub ClientHandler (send() = no-op) + BombermanServer(0)
 * (constructeur sûr, aucun socket ouvert).
 * Toutes les commandes sont testées en isolation sans réseau réel.
 */
class MessageRouterTest {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static ClientHandler stub(BombermanServer server, String pseudo) {
        ClientHandler h = new ClientHandler(null, server) {
            @Override public synchronized void send(Message msg) { /* no-op */ }
        };
        h.setPseudo(pseudo);
        return h;
    }

    /**
     * Couloir minimal : 2 cellules FLOOR séparées — utilisé pour créer
     * une GameSession sans la démarrer.
     */
    private static Maze simpleMaze() {
        Maze maze = new Maze(5, 5);
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                maze.getCell(x, y).setType(CellType.WALL);
        maze.getCell(1, 2).setType(CellType.FLOOR);
        maze.getCell(3, 2).setType(CellType.FLOOR);
        return maze;
    }

    // -----------------------------------------------------------------------
    // MessageRouter — Singleton
    // -----------------------------------------------------------------------

    @Test
    void getInstanceReturnsSameReference() {
        MessageRouter a = MessageRouter.getInstance();
        MessageRouter b = MessageRouter.getInstance();
        assertSame(a, b);
    }

    @Test
    void getInstanceIsNotNull() {
        assertNotNull(MessageRouter.getInstance());
    }

    // -----------------------------------------------------------------------
    // MessageRouter.route() — type non enregistré → Logger.error(), pas d'exception
    // -----------------------------------------------------------------------

    @Test
    void routeUnhandledTypeDoesNotThrow() {
        GameStateMessage msg = new GameStateMessage(
                new GameStateMessage.PlayerState[0],
                new GameStateMessage.BombState[0],
                new GameStateMessage.PowerUpState[0],
                null
        );
        ClientHandler stub = new ClientHandler(null, null);
        assertDoesNotThrow(() -> MessageRouter.getInstance().route(msg, stub));
    }

    // -----------------------------------------------------------------------
    // MessageRouter.route() — type enregistré → branche cmd != null couverte
    // -----------------------------------------------------------------------

    @Test
    void routeKnownTypeInvokesCommand() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Guest");
        assertDoesNotThrow(() -> MessageRouter.getInstance().route(
                new ConnectMessage("RouteTest"), sender));
        assertEquals("RouteTest", sender.getPseudo());
    }

    // -----------------------------------------------------------------------
    // ConnectCommand
    // -----------------------------------------------------------------------

    @Test
    void connectCommandSetsClientIdAndPseudo() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Guest");
        new ConnectCommand().execute(new ConnectMessage("Alice"), sender);
        assertEquals("Alice", sender.getPseudo());
        assertTrue(sender.getClientId() > 0);
    }

    // -----------------------------------------------------------------------
    // RequestLobbyStateCommand
    // -----------------------------------------------------------------------

    @Test
    void requestLobbyStateCommandWithNullLobbyIdIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "X");
        // sender.getLobbyId() == null → lobby == null → return immédiatement
        assertDoesNotThrow(() -> new RequestLobbyStateCommand().execute(
                new RequestLobbyStateMessage(), sender));
    }

    @Test
    void requestLobbyStateCommandWithValidLobbyReturnsState() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("State");
        ClientHandler sender = stub(server, "X");
        sender.setLobbyId(lobby.getId());
        // lobby trouvé → sender.send(lobby.buildUpdateMessage()) → no-op
        assertDoesNotThrow(() -> new RequestLobbyStateCommand().execute(
                new RequestLobbyStateMessage(), sender));
    }

    // -----------------------------------------------------------------------
    // JoinLobbyCommand
    // -----------------------------------------------------------------------

    @Test
    void joinLobbyCommandCreatesNewLobbyWithName() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        new JoinLobbyCommand().execute(new JoinLobbyMessage("", "My Lobby"), sender);
        assertNotNull(sender.getLobbyId(), "Le joueur doit avoir rejoint le salon créé");
    }

    @Test
    void joinLobbyCommandCreatesLobbyWithDefaultNameWhenEmpty() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        // lobbyName vide → nom = sender.getPseudo() + "'s lobby"
        new JoinLobbyCommand().execute(new JoinLobbyMessage("", ""), sender);
        assertNotNull(sender.getLobbyId());
    }

    @Test
    void joinLobbyCommandCreatesLobbyWithAI() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        // aiCount > 0 → log "— N IA"
        new JoinLobbyCommand().execute(new JoinLobbyMessage("", "AI Lobby", 2), sender);
        assertNotNull(sender.getLobbyId());
        Lobby created = server.getLobbyManager().getLobby(sender.getLobbyId());
        assertNotNull(created);
        assertEquals(2, created.getAiCount());
    }

    @Test
    void joinLobbyCommandJoinsExistingLobby() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("Existing");
        ClientHandler sender = stub(server, "Alice");
        new JoinLobbyCommand().execute(new JoinLobbyMessage(lobby.getId(), ""), sender);
        assertEquals(lobby.getId(), sender.getLobbyId());
        assertEquals(1, lobby.getPlayerCount());
    }

    @Test
    void joinLobbyCommandReturnsListWhenLobbyNotFound() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        // Salon introuvable → lobby == null → envoie liste et retour
        new JoinLobbyCommand().execute(new JoinLobbyMessage("nonexistent", ""), sender);
        assertNull(sender.getLobbyId(), "Joueur ne doit pas avoir de lobbyId");
    }

    @Test
    void joinLobbyCommandReturnsListWhenLobbyFull() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("Full");
        for (int i = 0; i < Lobby.MAX_PLAYERS; i++) {
            lobby.addPlayer(stub(server, "P" + i));
        }
        ClientHandler latecomer = stub(server, "Latecomer");
        // lobby.addPlayer(latecomer) → false (plein) → envoie liste et retour
        new JoinLobbyCommand().execute(new JoinLobbyMessage(lobby.getId(), ""), latecomer);
        assertNull(latecomer.getLobbyId(), "Le salon est plein → lobbyId non assigné");
    }

    // -----------------------------------------------------------------------
    // LeaveLobbyCommand
    // -----------------------------------------------------------------------

    @Test
    void leaveLobbyCommandWithNullLobbyIdIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        // sender.getLobbyId() == null → return immédiatement
        assertDoesNotThrow(() -> new LeaveLobbyCommand().execute(
                new LeaveLobbyMessage(), sender));
        assertNull(sender.getLobbyId());
    }

    @Test
    void leaveLobbyCommandWithUnknownLobbyIdClearsId() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        sender.setLobbyId("unknown-id");
        // lobby introuvable → setLobbyId(null) + broadcastLobbyList()
        assertDoesNotThrow(() -> new LeaveLobbyCommand().execute(
                new LeaveLobbyMessage(), sender));
        assertNull(sender.getLobbyId());
    }

    @Test
    void leaveLobbyCommandRemovesLobbyWhenEmpty() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("ToRemove");
        ClientHandler sender = stub(server, "Alice");
        lobby.addPlayer(sender);
        sender.setLobbyId(lobby.getId());

        new LeaveLobbyCommand().execute(new LeaveLobbyMessage(), sender);

        assertNull(sender.getLobbyId(), "lobbyId doit être vidé après départ");
        assertNull(server.getLobbyManager().getLobby(lobby.getId()),
                "Salon vide doit être supprimé");
    }

    @Test
    void leaveLobbyCommandBroadcastsWhenPlayersRemain() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("NotEmpty");
        ClientHandler p1 = stub(server, "Alice");
        ClientHandler p2 = stub(server, "Bob");
        lobby.addPlayer(p1);
        lobby.addPlayer(p2);
        p1.setLobbyId(lobby.getId());

        assertDoesNotThrow(() -> new LeaveLobbyCommand().execute(
                new LeaveLobbyMessage(), p1));

        assertNull(p1.getLobbyId());
        assertNotNull(server.getLobbyManager().getLobby(lobby.getId()),
                "Salon non-vide ne doit pas être supprimé");
        assertEquals(1, lobby.getPlayerCount());
    }

    // -----------------------------------------------------------------------
    // ChatCommand
    // -----------------------------------------------------------------------

    @Test
    void chatCommandWithNullLobbyIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        // sender.getLobbyId() == null → lobby == null → return
        assertDoesNotThrow(() -> new ChatCommand().execute(
                new ChatMessage("Alice", "Hello"), sender));
    }

    @Test
    void chatCommandBroadcastsMessageToLobby() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("Chat");
        ClientHandler sender = stub(server, "Alice");
        lobby.addPlayer(sender);
        sender.setLobbyId(lobby.getId());
        assertDoesNotThrow(() -> new ChatCommand().execute(
                new ChatMessage("Alice", "Hello!"), sender));
    }

    // -----------------------------------------------------------------------
    // PlayerMoveCommand
    // -----------------------------------------------------------------------

    @Test
    void playerMoveCommandWithNullLobbyIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        assertDoesNotThrow(() -> new PlayerMoveCommand().execute(
                new PlayerMoveMessage(Direction.RIGHT), sender));
    }

    @Test
    void playerMoveCommandWithNullSessionIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("NoSession");
        ClientHandler sender = stub(server, "Alice");
        sender.setLobbyId(lobby.getId());
        // lobby.getGameSession() == null → return
        assertDoesNotThrow(() -> new PlayerMoveCommand().execute(
                new PlayerMoveMessage(Direction.LEFT), sender));
    }

    @Test
    void playerMoveCommandWithActiveSessionEnqueuesMove() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("WithSession");
        Player p = new Player(1, 1, 2);
        GameSession session = new GameSession(
                lobby, simpleMaze(), List.of(p), new HashMap<>());
        // session non démarrée — enqueueMove() ajoute à la file sans crash
        lobby.setGameSession(session);

        ClientHandler sender = stub(server, "Alice");
        sender.setClientId(1);
        sender.setLobbyId(lobby.getId());
        assertDoesNotThrow(() -> new PlayerMoveCommand().execute(
                new PlayerMoveMessage(Direction.RIGHT), sender));
    }

    // -----------------------------------------------------------------------
    // BombPlaceCommand
    // -----------------------------------------------------------------------

    @Test
    void bombPlaceCommandWithNullLobbyIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        assertDoesNotThrow(() -> new BombPlaceCommand().execute(
                new BombPlaceMessage(), sender));
    }

    @Test
    void bombPlaceCommandWithNullSessionIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("NoSession");
        ClientHandler sender = stub(server, "Alice");
        sender.setLobbyId(lobby.getId());
        // lobby.getGameSession() == null → return
        assertDoesNotThrow(() -> new BombPlaceCommand().execute(
                new BombPlaceMessage(), sender));
    }

    @Test
    void bombPlaceCommandWithActiveSessionEnqueuesBomb() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("WithSession");
        Player p = new Player(1, 1, 2);
        GameSession session = new GameSession(
                lobby, simpleMaze(), List.of(p), new HashMap<>());
        lobby.setGameSession(session);

        ClientHandler sender = stub(server, "Alice");
        sender.setClientId(1);
        sender.setLobbyId(lobby.getId());
        assertDoesNotThrow(() -> new BombPlaceCommand().execute(
                new BombPlaceMessage(), sender));
    }

    // -----------------------------------------------------------------------
    // GameInitAckCommand
    // -----------------------------------------------------------------------

    @Test
    void gameInitAckCommandWithNullLobbyIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        assertDoesNotThrow(() -> new GameInitAckCommand().execute(
                new GameInitAckMessage(), sender));
    }

    @Test
    void gameInitAckCommandWithWaitingLobbyIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("Waiting");
        ClientHandler sender = stub(server, "Alice");
        sender.setLobbyId(lobby.getId());
        // !lobby.isStarting() → return sans appeler recordAck
        assertDoesNotThrow(() -> new GameInitAckCommand().execute(
                new GameInitAckMessage(), sender));
        assertTrue(lobby.isWaiting(), "Le salon doit rester en attente");
    }

    @Test
    void gameInitAckCommandWithStartingLobbyCallsRecordAck() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("Starting");
        ClientHandler p1 = stub(server, "P1");
        ClientHandler p2 = stub(server, "P2");
        lobby.addPlayer(p1);
        lobby.addPlayer(p2);
        lobby.toggleReady(p1);
        lobby.toggleReady(p2); // → StartingState (2 humains tous prêts)
        assertTrue(lobby.isStarting());

        // p1 envoie son ACK (p2 ne l'a pas encore → allAcked=false → reste Starting)
        p1.setLobbyId(lobby.getId());
        assertDoesNotThrow(() -> new GameInitAckCommand().execute(
                new GameInitAckMessage(), p1));
        assertTrue(lobby.isStarting(), "Toujours Starting : p2 n'a pas encore ACKé");

        // Nettoyage : annuler le countdown pour ne pas laisser de thread daemon actif
        lobby.toggleReady(p1); // StartingState.onToggleReady → WaitingState
        assertTrue(lobby.isWaiting());
    }

    // -----------------------------------------------------------------------
    // PlayerReadyCommand
    // -----------------------------------------------------------------------

    @Test
    void playerReadyCommandWithNullLobbyIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler sender = stub(server, "Alice");
        assertDoesNotThrow(() -> new PlayerReadyCommand().execute(
                new LeaveLobbyMessage(), sender));
    }

    @Test
    void playerReadyCommandTogglesReadyInWaitingLobby() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("Ready");
        ClientHandler sender = stub(server, "Alice");
        lobby.addPlayer(sender);
        sender.setLobbyId(lobby.getId());
        // 1 joueur sans IA → allReady() = false → pas de transition
        assertDoesNotThrow(() -> new PlayerReadyCommand().execute(
                new LeaveLobbyMessage(), sender));
        assertTrue(lobby.isWaiting(), "1 joueur seul ne suffit pas à lancer la partie");
    }

    @Test
    void playerReadyCommandWithInGameLobbyIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        Lobby lobby = server.getLobbyManager().createLobby("InGame");
        lobby.setAiCount(1); // 1 IA → 1 humain suffit
        ClientHandler p1 = stub(server, "P1");
        lobby.addPlayer(p1);
        lobby.toggleReady(p1); // → StartingState
        lobby.recordAck(p1);   // → InGameState (allAcked=true avec 1 humain)
        assertTrue(lobby.isInGame());

        // Appel de PlayerReadyCommand en InGameState → isInGame() = true → return
        ClientHandler sender = stub(server, "Alice");
        sender.setLobbyId(lobby.getId());
        assertDoesNotThrow(() -> new PlayerReadyCommand().execute(
                new LeaveLobbyMessage(), sender));
        assertTrue(lobby.isInGame(), "Le salon doit rester InGame");
    }
}
