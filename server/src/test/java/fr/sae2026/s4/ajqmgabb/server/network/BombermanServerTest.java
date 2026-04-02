package fr.sae2026.s4.ajqmgabb.server.network;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires de BombermanServer.
 *
 * BombermanServer(port) est sûr sans appeler start() :
 * le constructeur crée seulement un UdpGameBroadcaster (pas de socket).
 * broadcastLobbyList() et removeClient() sont testés sur une liste de clients vide.
 */
class BombermanServerTest {

    /** Stub ClientHandler : send() est no-op pour éviter tout I/O. */
    private static ClientHandler stub(BombermanServer server, String pseudo) {
        ClientHandler h = new ClientHandler(null, server) {
            @Override
            public synchronized void send(Message msg) { /* no-op */ }
        };
        h.setPseudo(pseudo);
        return h;
    }

    // -----------------------------------------------------------------------
    // Constructor
    // -----------------------------------------------------------------------

    @Test
    void constructorDoesNotOpenSocket() {
        assertDoesNotThrow(() -> new BombermanServer(0));
    }

    @Test
    void getLobbyManagerReturnsNonNull() {
        BombermanServer server = new BombermanServer(0);
        assertNotNull(server.getLobbyManager());
    }

    @Test
    void getUdpBroadcasterReturnsNonNull() {
        BombermanServer server = new BombermanServer(0);
        assertNotNull(server.getUdpBroadcaster());
    }

    // -----------------------------------------------------------------------
    // broadcastLobbyList — liste de clients vide (déjà couverte via InGameState,
    // mais on documente le comportement explicitement)
    // -----------------------------------------------------------------------

    @Test
    void broadcastLobbyListWithNoClientsDoesNotThrow() {
        BombermanServer server = new BombermanServer(0);
        server.getLobbyManager().createLobby("Test");
        assertDoesNotThrow(server::broadcastLobbyList);
    }

    // -----------------------------------------------------------------------
    // removeClient — getLobbyId() == null → simple retrait de la liste
    // -----------------------------------------------------------------------

    @Test
    void removeClientWithNoLobbyIdIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler h = stub(server, "X");
        // getLobbyId() == null par défaut → branche if false → juste clients.remove()
        assertDoesNotThrow(() -> server.removeClient(h));
    }

    // -----------------------------------------------------------------------
    // removeClient — lobbyId non null mais lobby introuvable
    // -----------------------------------------------------------------------

    @Test
    void removeClientWithUnknownLobbyIdIsNoOp() {
        BombermanServer server = new BombermanServer(0);
        ClientHandler h = stub(server, "Y");
        h.setLobbyId("unknown-id");
        // getLobbyId() != null, mais getLobby("unknown-id") == null → rien
        assertDoesNotThrow(() -> server.removeClient(h));
    }

    // -----------------------------------------------------------------------
    // removeClient — lobby vide après déconnexion → suppression du salon
    // -----------------------------------------------------------------------

    @Test
    void removeClientFromEmptyLobbyRemovesLobby() {
        BombermanServer server = new BombermanServer(0);
        LobbyManager mgr = server.getLobbyManager();
        Lobby lobby = mgr.createLobby("ToRemove");
        String lobbyId = lobby.getId();

        ClientHandler h = stub(server, "Disconnected");
        h.setLobbyId(lobbyId);
        // handler n'a pas été ajouté comme joueur → lobby.getPlayerCount() == 0
        // → removeClient supprime le salon
        server.removeClient(h);

        assertNull(mgr.getLobby(lobbyId),
                "Le salon vide doit être supprimé après la déconnexion");
    }

    // -----------------------------------------------------------------------
    // removeClient — lobby avec d'autres joueurs → broadcast (pas de suppression)
    // -----------------------------------------------------------------------

    @Test
    void removeClientFromNonEmptyLobbyDoesNotRemoveLobby() {
        BombermanServer server = new BombermanServer(0);
        LobbyManager mgr = server.getLobbyManager();
        Lobby lobby = mgr.createLobby("NotEmpty");
        String lobbyId = lobby.getId();

        // Ajouter un joueur restant via addPlayer (API publique)
        ClientHandler remaining = stub(server, "Remaining");
        lobby.addPlayer(remaining);

        ClientHandler h = stub(server, "Disconnected");
        h.setLobbyId(lobbyId);
        // lobby.getPlayerCount() == 1 (remaining) → pas de suppression
        // → lobby.broadcast(buildUpdateMessage()) est appelé
        // broadcast() itère sur [remaining] et appelle remaining.send() → no-op
        server.removeClient(h);

        assertNotNull(mgr.getLobby(lobbyId),
                "Le salon non-vide ne doit pas être supprimé");
    }

    // -----------------------------------------------------------------------
    // stop — ne doit pas lever d'exception sans start() préalable
    // -----------------------------------------------------------------------

    @Test
    void stopWithoutStartDoesNotThrow() {
        BombermanServer server = new BombermanServer(0);
        assertDoesNotThrow(server::stop);
    }
}
