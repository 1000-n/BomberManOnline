package fr.sae2026.s4.ajqmgabb.common.network;

import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;
import org.junit.jupiter.api.Test;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Couvre les branches non testées de JoinLobbyMessage :
 * - algorithme null → DFS par défaut
 * - ordinal inconnu à la désérialisation → DFS par défaut
 */
class JoinLobbyMessageExtendedTest {

    // -----------------------------------------------------------------------
    // Constructeur 6-arg avec algorithm = null → DFS
    // -----------------------------------------------------------------------

    @Test
    void nullAlgorithmFallsBackToDfs() {
        JoinLobbyMessage msg = new JoinLobbyMessage("", "Test", 0, 11, 11, null);
        assertEquals(GenerationAlgorithm.DFS, msg.getAlgorithm());
    }

    // -----------------------------------------------------------------------
    // read() avec ordinal inconnu → DFS
    // -----------------------------------------------------------------------

    @Test
    void unknownAlgorithmOrdinalFallsBackToDfsOnRead() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);

        // 1. Type byte JOIN_LOBBY
        dos.writeByte(MessageType.JOIN_LOBBY.ordinal());
        // 2. Données brutes (writeData order)
        dos.writeUTF("lobby-id");
        dos.writeUTF("lobby-name");
        dos.writeInt(0);    // aiCount
        dos.writeInt(11);   // width
        dos.writeInt(11);   // height
        dos.writeByte(99);  // ordinal inconnu → DFS fallback
        dos.flush();

        DataInputStream dis = new DataInputStream(
                new ByteArrayInputStream(baos.toByteArray()));
        JoinLobbyMessage back = (JoinLobbyMessage) Message.readFrom(dis);

        assertEquals(GenerationAlgorithm.DFS, back.getAlgorithm());
        assertEquals("lobby-id",   back.getLobbyId());
        assertEquals("lobby-name", back.getLobbyName());
    }

    // -----------------------------------------------------------------------
    // Null lobbyName → vide
    // -----------------------------------------------------------------------

    @Test
    void nullLobbyNameBecomesEmptyString() {
        JoinLobbyMessage msg = new JoinLobbyMessage("id", null);
        assertEquals("", msg.getLobbyName());
    }
}
