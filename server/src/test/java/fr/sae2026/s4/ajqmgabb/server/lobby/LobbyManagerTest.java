package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.server.network.BombermanServer;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests du registre des salons.
 * Le BombermanServer est null : aucun réseau n'est utilisé.
 * Les méthodes testées (createLobby, getLobby, removeLobby,
 * buildLobbyListMessage) n'appellent pas le serveur.
 */
class LobbyManagerTest {

    private LobbyManager manager;

    @BeforeEach
    void setUp() {
        manager = new LobbyManager(null);
    }

    // -----------------------------------------------------------------------
    // Création
    // -----------------------------------------------------------------------

    @Test
    void createLobbyReturnsNonNull() {
        assertNotNull(manager.createLobby("Salon 1"));
    }

    @Test
    void createLobbyAssignsNonNullId() {
        Lobby lobby = manager.createLobby("Test");
        assertNotNull(lobby.getId());
        assertFalse(lobby.getId().isBlank());
    }

    @Test
    void createTwoLobbiesHaveDifferentIds() {
        Lobby a = manager.createLobby("A");
        Lobby b = manager.createLobby("B");
        assertNotEquals(a.getId(), b.getId());
    }

    @Test
    void createLobbyWithAiSetsAiCount() {
        Lobby lobby = manager.createLobby("IA Lobby", 3);
        assertEquals(3, lobby.getAiCount());
    }

    // -----------------------------------------------------------------------
    // Récupération
    // -----------------------------------------------------------------------

    @Test
    void getLobbyReturnsCreatedLobby() {
        Lobby created = manager.createLobby("Retrieval");
        Lobby found   = manager.getLobby(created.getId());
        assertSame(created, found);
    }

    @Test
    void getLobbyReturnsNullForUnknownId() {
        assertNull(manager.getLobby("inexistant-id-xyz"));
    }

    @Test
    void getLobbyReturnsNullForNullId() {
        assertNull(manager.getLobby(null));
    }

    // -----------------------------------------------------------------------
    // Suppression
    // -----------------------------------------------------------------------

    @Test
    void removeLobbyMakesItUnfindable() {
        Lobby lobby = manager.createLobby("ToRemove");
        String id = lobby.getId();
        manager.removeLobby(id);
        assertNull(manager.getLobby(id));
    }

    @Test
    void removeLobbyReducesList() {
        manager.createLobby("A");
        Lobby b = manager.createLobby("B");
        manager.removeLobby(b.getId());
        assertEquals(1, manager.getLobbies().size());
    }

    @Test
    void removeNonExistentLobbyIsNoOp() {
        manager.createLobby("X");
        assertDoesNotThrow(() -> manager.removeLobby("inexistant"));
        assertEquals(1, manager.getLobbies().size());
    }

    // -----------------------------------------------------------------------
    // getLobbies
    // -----------------------------------------------------------------------

    @Test
    void getLobbiesIsEmptyInitially() {
        assertTrue(manager.getLobbies().isEmpty());
    }

    @Test
    void getLobbiesReflectsCreatedLobbies() {
        manager.createLobby("A");
        manager.createLobby("B");
        manager.createLobby("C");
        assertEquals(3, manager.getLobbies().size());
    }

    @Test
    void getLobbiesReturnsDefensiveCopy() {
        manager.createLobby("A");
        List<Lobby> copy = manager.getLobbies();
        manager.createLobby("B"); // ne modifie pas la copie
        assertEquals(1, copy.size());
    }

    // -----------------------------------------------------------------------
    // buildLobbyListMessage
    // -----------------------------------------------------------------------

    @Test
    void lobbyListMessageIsEmptyWhenNoLobbies() {
        LobbyListMessage msg = manager.buildLobbyListMessage();
        assertTrue(msg.getLobbies().isEmpty());
    }

    @Test
    void lobbyListMessageContainsOneEntryPerLobby() {
        manager.createLobby("Lobby 1");
        manager.createLobby("Lobby 2");
        LobbyListMessage msg = manager.buildLobbyListMessage();
        assertEquals(2, msg.getLobbies().size());
    }

    @Test
    void lobbyListMessageStatusWaitingForEmptyLobby() {
        manager.createLobby("Vide");
        LobbyListMessage msg = manager.buildLobbyListMessage();
        String label = msg.getLobbies().get(0).name();
        assertTrue(label.contains("[EN ATTENTE]"),
                "Statut attendu '[EN ATTENTE]' mais reçu : " + label);
    }

    @Test
    void lobbyListMessageStatusFullWhenAtMaxPlayers() {
        Lobby lobby = manager.createLobby("Plein");
        // Ajouter MAX_PLAYERS stubs directement (accès package-private)
        for (int i = 0; i < Lobby.MAX_PLAYERS; i++) {
            lobby.players.add(new ClientHandler(null, null));
        }
        LobbyListMessage msg = manager.buildLobbyListMessage();
        assertTrue(msg.getLobbies().get(0).name().contains("[PLEIN]"));
    }

    // -----------------------------------------------------------------------
    // buildLobbyListMessage — [PARTIE EN COURS]
    // -----------------------------------------------------------------------

    @Test
    void buildLobbyListMessageStatusInGameWhenInProgress() {
        // BombermanServer(0) : sûr — aucun socket n'est ouvert dans le constructeur
        BombermanServer serverStub = new BombermanServer(0);
        LobbyManager mgr = new LobbyManager(serverStub);
        Lobby lobby = mgr.createLobby("En cours");
        // transitionTo est package-private et accessible depuis ce package
        // InGameState.onEnter() appelle server.broadcastLobbyList() qui itère
        // sur une liste de clients vide → sans danger
        lobby.transitionTo(new InGameState(lobby));
        LobbyListMessage msg = mgr.buildLobbyListMessage();
        assertTrue(msg.getLobbies().get(0).name().contains("[PARTIE EN COURS]"));
    }
}
