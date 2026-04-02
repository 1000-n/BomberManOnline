package fr.sae2026.s4.ajqmgabb.common.network;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import org.junit.jupiter.api.Test;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vérifie que chaque message peut être sérialisé en binaire puis
 * désérialisé sans perte d'information (roundtrip send→readFrom).
 */
class NetworkMessageRoundtripTest {

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private static Message roundtrip(Message original) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        original.send(new DataOutputStream(baos));
        DataInputStream dis = new DataInputStream(
                new ByteArrayInputStream(baos.toByteArray()));
        return Message.readFrom(dis);
    }

    // -----------------------------------------------------------------------
    // ConnectMessage
    // -----------------------------------------------------------------------

    @Test
    void connectMessageRoundtrip() throws IOException {
        ConnectMessage msg = new ConnectMessage("AliceInWonderland");
        ConnectMessage back = (ConnectMessage) roundtrip(msg);
        assertEquals(MessageType.CONNECT, back.getType());
        assertEquals("AliceInWonderland", back.getPseudo());
    }

    @Test
    void connectMessageWithEmptyPseudo() throws IOException {
        ConnectMessage msg  = new ConnectMessage("");
        ConnectMessage back = (ConnectMessage) roundtrip(msg);
        assertEquals("", back.getPseudo());
    }

    // -----------------------------------------------------------------------
    // ChatMessage
    // -----------------------------------------------------------------------

    @Test
    void chatMessageRoundtrip() throws IOException {
        ChatMessage msg  = new ChatMessage("Bob", "Salut tout le monde!");
        ChatMessage back = (ChatMessage) roundtrip(msg);
        assertEquals(MessageType.CHAT_MESSAGE, back.getType());
        assertEquals("Bob",                    back.getSenderPseudo());
        assertEquals("Salut tout le monde!",   back.getContent());
    }

    @Test
    void chatMessageWithSpecialChars() throws IOException {
        ChatMessage msg  = new ChatMessage("Ñoño", "Héllo Wörld 🎮");
        ChatMessage back = (ChatMessage) roundtrip(msg);
        assertEquals("Ñoño",          back.getSenderPseudo());
        assertEquals("Héllo Wörld 🎮", back.getContent());
    }

    // -----------------------------------------------------------------------
    // PlayerMoveMessage
    // -----------------------------------------------------------------------

    @Test
    void playerMoveRoundtripUp() throws IOException {
        PlayerMoveMessage msg  = new PlayerMoveMessage(Direction.UP);
        PlayerMoveMessage back = (PlayerMoveMessage) roundtrip(msg);
        assertEquals(MessageType.PLAYER_MOVE, back.getType());
        assertEquals(Direction.UP,            back.getDirection());
    }

    @Test
    void playerMoveRoundtripAllDirections() throws IOException {
        for (Direction dir : Direction.values()) {
            PlayerMoveMessage back = (PlayerMoveMessage) roundtrip(new PlayerMoveMessage(dir));
            assertEquals(dir, back.getDirection(), "Direction " + dir + " non préservée");
        }
    }

    // -----------------------------------------------------------------------
    // GameOverMessage
    // -----------------------------------------------------------------------

    @Test
    void gameOverRoundtripWithWinner() throws IOException {
        GameOverMessage msg  = new GameOverMessage(42, "VainqueurX");
        GameOverMessage back = (GameOverMessage) roundtrip(msg);
        assertEquals(MessageType.GAME_OVER, back.getType());
        assertEquals(42,          back.getWinnerId());
        assertEquals("VainqueurX", back.getWinnerPseudo());
    }

    @Test
    void gameOverRoundtripDrawGame() throws IOException {
        GameOverMessage msg  = new GameOverMessage(-1, "Match nul");
        GameOverMessage back = (GameOverMessage) roundtrip(msg);
        assertEquals(-1,        back.getWinnerId());
        assertEquals("Match nul", back.getWinnerPseudo());
    }

    @Test
    void gameOverWithNullPseudoBecomesEmptyString() throws IOException {
        GameOverMessage msg  = new GameOverMessage(1, null);
        GameOverMessage back = (GameOverMessage) roundtrip(msg);
        assertEquals("", back.getWinnerPseudo());
    }

    // -----------------------------------------------------------------------
    // BombExplodeMessage
    // -----------------------------------------------------------------------

    @Test
    void bombExplodeRoundtripPreservesAllCells() throws IOException {
        int[] cells = {1, 2, 3, 4, 5, 6};
        BombExplodeMessage msg  = new BombExplodeMessage(7, cells);
        BombExplodeMessage back = (BombExplodeMessage) roundtrip(msg);
        assertEquals(MessageType.BOMB_EXPLODE, back.getType());
        assertEquals(7,                        back.getBombId());
        assertArrayEquals(cells,               back.getAffectedCells());
    }

    @Test
    void bombExplodeWithEmptyCellArray() throws IOException {
        BombExplodeMessage msg  = new BombExplodeMessage(0, new int[0]);
        BombExplodeMessage back = (BombExplodeMessage) roundtrip(msg);
        assertEquals(0, back.getAffectedCells().length);
    }

    // -----------------------------------------------------------------------
    // LobbyUpdateMessage
    // -----------------------------------------------------------------------

    @Test
    void lobbyUpdateRoundtripPreservesAllFields() throws IOException {
        String[]  pseudos = {"Alice", "Bob", "Charlie"};
        boolean[] ready   = {true, false, true};
        LobbyUpdateMessage msg  = new LobbyUpdateMessage("lobby-123", pseudos, ready, 4);
        LobbyUpdateMessage back = (LobbyUpdateMessage) roundtrip(msg);
        assertEquals(MessageType.LOBBY_UPDATE, back.getType());
        assertEquals("lobby-123",              back.getLobbyId());
        assertEquals(4,                        back.getMaxPlayers());
        assertArrayEquals(pseudos,             back.getPlayerPseudos());
        assertArrayEquals(ready,               back.getReadyFlags());
    }

    @Test
    void lobbyUpdateWithNoPlayers() throws IOException {
        LobbyUpdateMessage msg  = new LobbyUpdateMessage("x", new String[0], new boolean[0], 4);
        LobbyUpdateMessage back = (LobbyUpdateMessage) roundtrip(msg);
        assertEquals(0, back.getPlayerPseudos().length);
        assertEquals(0, back.getReadyFlags().length);
    }

    // -----------------------------------------------------------------------
    // CountdownMessage
    // -----------------------------------------------------------------------

    @Test
    void countdownRoundtrip() throws IOException {
        CountdownMessage msg  = new CountdownMessage(7);
        CountdownMessage back = (CountdownMessage) roundtrip(msg);
        assertEquals(MessageType.COUNTDOWN, back.getType());
        assertEquals(7,                     back.getSecondsLeft());
    }

    // -----------------------------------------------------------------------
    // PlayerDeathMessage
    // -----------------------------------------------------------------------

    @Test
    void playerDeathRoundtrip() throws IOException {
        PlayerDeathMessage msg  = new PlayerDeathMessage(99);
        PlayerDeathMessage back = (PlayerDeathMessage) roundtrip(msg);
        assertEquals(MessageType.PLAYER_DEATH, back.getType());
        assertEquals(99,                       back.getPlayerId());
    }

    // -----------------------------------------------------------------------
    // Type byte est bien l'ordinal
    // -----------------------------------------------------------------------

    @Test
    void firstByteIsMessageTypeOrdinal() throws IOException {
        ChatMessage msg = new ChatMessage("x", "y");
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        msg.send(new DataOutputStream(baos));
        int firstByte = baos.toByteArray()[0] & 0xFF;
        assertEquals(MessageType.CHAT_MESSAGE.ordinal(), firstByte);
    }
}
