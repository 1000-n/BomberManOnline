package fr.sae2026.s4.ajqmgabb.common.network;

import fr.sae2026.s4.ajqmgabb.common.model.entity.PowerUpType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;
import org.junit.jupiter.api.Test;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Roundtrip (send → readFrom) pour les messages non couverts
 * par NetworkMessageRoundtripTest : GameStateMessage, GameInitMessage,
 * JoinLobbyMessage, LobbyListMessage, NuclearExplodeMessage,
 * et messages sans payload.
 */
class NetworkMessageRoundtripExtendedTest {

    private static Message roundtrip(Message original) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        original.send(new DataOutputStream(baos));
        DataInputStream dis = new DataInputStream(
                new ByteArrayInputStream(baos.toByteArray()));
        return Message.readFrom(dis);
    }

    // -----------------------------------------------------------------------
    // GameStateMessage
    // -----------------------------------------------------------------------

    @Test
    void gameStateRoundtripWithAllFields() throws IOException {
        GameStateMessage.PlayerState[] players = {
            new GameStateMessage.PlayerState(1, 3, 4, 2, true,  2, false, false),
            new GameStateMessage.PlayerState(2, 7, 2, 0, false, 0, true,  true)
        };
        GameStateMessage.BombState[] bombs = {
            new GameStateMessage.BombState(10, 5, 5, 2500L)
        };
        GameStateMessage.PowerUpState[] powerUps = {
            new GameStateMessage.PowerUpState(2, 2, PowerUpType.SPEED_BOOST),
            new GameStateMessage.PowerUpState(8, 8, PowerUpType.STAR)
        };
        GameStateMessage.NuclearBombState nuclear =
            new GameStateMessage.NuclearBombState(4, 4, true, 3000L);

        GameStateMessage msg  = new GameStateMessage(players, bombs, powerUps, nuclear);
        GameStateMessage back = (GameStateMessage) roundtrip(msg);

        assertEquals(MessageType.GAME_STATE, back.getType());

        GameStateMessage.PlayerState[] rPlayers = back.getPlayers();
        assertEquals(2, rPlayers.length);
        assertEquals(1,     rPlayers[0].id());
        assertEquals(3,     rPlayers[0].x());
        assertEquals(4,     rPlayers[0].y());
        assertEquals(2,     rPlayers[0].hp());
        assertTrue(rPlayers[0].alive());
        assertEquals(2,     rPlayers[0].availableBombs());
        assertFalse(rPlayers[0].speedBoosted());
        assertFalse(rPlayers[0].invincible());
        assertFalse(rPlayers[1].alive());
        assertTrue(rPlayers[1].speedBoosted());
        assertTrue(rPlayers[1].invincible());

        GameStateMessage.BombState[] rBombs = back.getBombs();
        assertEquals(1, rBombs.length);
        assertEquals(10,    rBombs[0].id());
        assertEquals(5,     rBombs[0].x());
        assertEquals(5,     rBombs[0].y());
        assertEquals(2500L, rBombs[0].fuseRemainingMs());

        GameStateMessage.PowerUpState[] rPu = back.getPowerUps();
        assertEquals(2, rPu.length);
        assertEquals(PowerUpType.SPEED_BOOST, rPu[0].type());
        assertEquals(PowerUpType.STAR,        rPu[1].type());

        GameStateMessage.NuclearBombState rNuclear = back.getNuclearBomb();
        assertNotNull(rNuclear);
        assertEquals(4,      rNuclear.x());
        assertEquals(4,      rNuclear.y());
        assertTrue(rNuclear.activated());
        assertEquals(3000L,  rNuclear.countdownRemainingMs());
    }

    @Test
    void gameStateRoundtripWithoutNuclearBomb() throws IOException {
        GameStateMessage msg  = new GameStateMessage(
            new GameStateMessage.PlayerState[0],
            new GameStateMessage.BombState[0],
            new GameStateMessage.PowerUpState[0],
            null
        );
        GameStateMessage back = (GameStateMessage) roundtrip(msg);
        assertNull(back.getNuclearBomb());
    }

    @Test
    void gameStateRoundtripWithEmptyArrays() throws IOException {
        GameStateMessage msg  = new GameStateMessage(
            new GameStateMessage.PlayerState[0],
            new GameStateMessage.BombState[0],
            new GameStateMessage.PowerUpState[0],
            null
        );
        GameStateMessage back = (GameStateMessage) roundtrip(msg);
        assertEquals(0, back.getPlayers().length);
        assertEquals(0, back.getBombs().length);
        assertEquals(0, back.getPowerUps().length);
    }

    @Test
    void gameStateRoundtripAllPowerUpTypes() throws IOException {
        GameStateMessage.PowerUpState[] pus = {
            new GameStateMessage.PowerUpState(1, 1, PowerUpType.SPEED_BOOST),
            new GameStateMessage.PowerUpState(2, 2, PowerUpType.EXTRA_HEART),
            new GameStateMessage.PowerUpState(3, 3, PowerUpType.STAR)
        };
        GameStateMessage msg  = new GameStateMessage(
            new GameStateMessage.PlayerState[0],
            new GameStateMessage.BombState[0],
            pus, null
        );
        GameStateMessage back = (GameStateMessage) roundtrip(msg);
        assertEquals(PowerUpType.EXTRA_HEART, back.getPowerUps()[1].type());
    }

    // -----------------------------------------------------------------------
    // GameInitMessage
    // -----------------------------------------------------------------------

    @Test
    void gameInitRoundtripPreservesAllFields() throws IOException {
        int w = 3, h = 2;
        byte[] cells = {0, 1, 0, 1, 0, 1};
        GameInitMessage.PlayerInfo[] players = {
            new GameInitMessage.PlayerInfo(1, "Alice", 1, 0, 3),
            new GameInitMessage.PlayerInfo(2, "Bob",   1, 1, 3)
        };
        GameInitMessage msg  = new GameInitMessage(1, players, w, h, cells);
        GameInitMessage back = (GameInitMessage) roundtrip(msg);

        assertEquals(MessageType.GAME_INIT, back.getType());
        assertEquals(1, back.getLocalPlayerId());
        assertEquals(w, back.getMazeWidth());
        assertEquals(h, back.getMazeHeight());
        assertArrayEquals(cells, back.getCells());

        GameInitMessage.PlayerInfo[] rPlayers = back.getPlayers();
        assertEquals(2,       rPlayers.length);
        assertEquals(1,       rPlayers[0].id());
        assertEquals("Alice", rPlayers[0].pseudo());
        assertEquals(1,       rPlayers[0].x());
        assertEquals(0,       rPlayers[0].y());
        assertEquals(3,       rPlayers[0].hp());
        assertEquals("Bob",   rPlayers[1].pseudo());
    }

    @Test
    void gameInitRoundtripNoPlayers() throws IOException {
        byte[] cells = {0, 0, 0, 0};
        GameInitMessage msg  = new GameInitMessage(7, new GameInitMessage.PlayerInfo[0], 2, 2, cells);
        GameInitMessage back = (GameInitMessage) roundtrip(msg);
        assertEquals(7, back.getLocalPlayerId());
        assertEquals(0, back.getPlayers().length);
        assertArrayEquals(cells, back.getCells());
    }

    // -----------------------------------------------------------------------
    // JoinLobbyMessage
    // -----------------------------------------------------------------------

    @Test
    void joinLobbyRoundtripJoinExistingLobby() throws IOException {
        JoinLobbyMessage msg  = new JoinLobbyMessage("lobby-42", "ignored");
        JoinLobbyMessage back = (JoinLobbyMessage) roundtrip(msg);

        assertEquals(MessageType.JOIN_LOBBY, back.getType());
        assertEquals("lobby-42", back.getLobbyId());
        assertFalse(back.isCreateNew());
        assertEquals(0, back.getAiCount());
    }

    @Test
    void joinLobbyRoundtripCreateNew() throws IOException {
        JoinLobbyMessage msg  = new JoinLobbyMessage("", "Ma partie");
        JoinLobbyMessage back = (JoinLobbyMessage) roundtrip(msg);

        assertTrue(back.isCreateNew());
        assertEquals("Ma partie", back.getLobbyName());
    }

    @Test
    void joinLobbyNullIdBecomesCreateNew() throws IOException {
        JoinLobbyMessage msg  = new JoinLobbyMessage(null, "Partie null");
        JoinLobbyMessage back = (JoinLobbyMessage) roundtrip(msg);
        assertTrue(back.isCreateNew());
    }

    @Test
    void joinLobbyNegativeAiCountClampedToZero() throws IOException {
        JoinLobbyMessage msg  = new JoinLobbyMessage("", "Test", -5);
        JoinLobbyMessage back = (JoinLobbyMessage) roundtrip(msg);
        assertEquals(0, back.getAiCount());
    }

    @Test
    void joinLobbyRoundtripWithAlgorithm() throws IOException {
        JoinLobbyMessage msg  = new JoinLobbyMessage(
            "", "Test", 2, 11, 13, GenerationAlgorithm.RANDOM_MERGE);
        JoinLobbyMessage back = (JoinLobbyMessage) roundtrip(msg);

        assertEquals(2,  back.getAiCount());
        assertEquals(11, back.getWidth());
        assertEquals(13, back.getHeight());
        assertEquals(GenerationAlgorithm.RANDOM_MERGE, back.getAlgorithm());
    }

    @Test
    void joinLobbyDefaultAlgorithmIsDfs() throws IOException {
        JoinLobbyMessage msg  = new JoinLobbyMessage("", "Default");
        JoinLobbyMessage back = (JoinLobbyMessage) roundtrip(msg);
        assertEquals(GenerationAlgorithm.DFS, back.getAlgorithm());
    }

    // -----------------------------------------------------------------------
    // LobbyListMessage
    // -----------------------------------------------------------------------

    @Test
    void lobbyListRoundtripWithEntries() throws IOException {
        java.util.List<LobbyListMessage.LobbyEntry> entries = java.util.List.of(
            new LobbyListMessage.LobbyEntry("l1", "Lobby Un",  2, 4),
            new LobbyListMessage.LobbyEntry("l2", "Lobby Deux", 1, 2)
        );
        LobbyListMessage msg  = new LobbyListMessage(entries);
        LobbyListMessage back = (LobbyListMessage) roundtrip(msg);

        assertEquals(MessageType.LOBBY_LIST, back.getType());
        assertEquals(2, back.getLobbies().size());
        LobbyListMessage.LobbyEntry e = back.getLobbies().get(0);
        assertEquals("l1",       e.id());
        assertEquals("Lobby Un", e.name());
        assertEquals(2,          e.playerCount());
        assertEquals(4,          e.maxPlayers());
    }

    @Test
    void lobbyListRoundtripEmpty() throws IOException {
        LobbyListMessage msg  = new LobbyListMessage(java.util.List.of());
        LobbyListMessage back = (LobbyListMessage) roundtrip(msg);
        assertTrue(back.getLobbies().isEmpty());
    }

    // -----------------------------------------------------------------------
    // NuclearExplodeMessage
    // -----------------------------------------------------------------------

    @Test
    void nuclearExplodeRoundtripPreservesCells() throws IOException {
        int[] cells = {1, 2, 3, 4, 5, 6};
        NuclearExplodeMessage msg  = new NuclearExplodeMessage(cells);
        NuclearExplodeMessage back = (NuclearExplodeMessage) roundtrip(msg);

        assertEquals(MessageType.NUCLEAR_EXPLODE, back.getType());
        assertArrayEquals(cells, back.getAffectedCells());
    }

    @Test
    void nuclearExplodeRoundtripEmptyCells() throws IOException {
        NuclearExplodeMessage msg  = new NuclearExplodeMessage(new int[0]);
        NuclearExplodeMessage back = (NuclearExplodeMessage) roundtrip(msg);
        assertEquals(0, back.getAffectedCells().length);
    }

    // -----------------------------------------------------------------------
    // Messages sans payload
    // -----------------------------------------------------------------------

    @Test
    void bombPlaceMessageRoundtrip() throws IOException {
        Message back = roundtrip(new BombPlaceMessage());
        assertInstanceOf(BombPlaceMessage.class, back);
        assertEquals(MessageType.BOMB_PLACE, back.getType());
    }

    @Test
    void playerReadyMessageRoundtrip() throws IOException {
        Message back = roundtrip(new PlayerReadyMessage());
        assertInstanceOf(PlayerReadyMessage.class, back);
        assertEquals(MessageType.PLAYER_READY, back.getType());
    }

    @Test
    void gameInitAckMessageRoundtrip() throws IOException {
        Message back = roundtrip(new GameInitAckMessage());
        assertInstanceOf(GameInitAckMessage.class, back);
        assertEquals(MessageType.GAME_INIT_ACK, back.getType());
    }

    @Test
    void leaveLobbyMessageRoundtrip() throws IOException {
        Message back = roundtrip(new LeaveLobbyMessage());
        assertInstanceOf(LeaveLobbyMessage.class, back);
        assertEquals(MessageType.LEAVE_LOBBY, back.getType());
    }

    @Test
    void requestLobbyStateMessageRoundtrip() throws IOException {
        Message back = roundtrip(new RequestLobbyStateMessage());
        assertInstanceOf(RequestLobbyStateMessage.class, back);
        assertEquals(MessageType.REQUEST_LOBBY_STATE, back.getType());
    }
}
