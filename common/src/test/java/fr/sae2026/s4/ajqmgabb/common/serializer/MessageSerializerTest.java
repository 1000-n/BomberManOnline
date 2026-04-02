package fr.sae2026.s4.ajqmgabb.common.serializer;

import fr.sae2026.s4.ajqmgabb.common.dto.NetworkMessage;
import fr.sae2026.s4.ajqmgabb.common.dto.PlayerInitDTO;
import fr.sae2026.s4.ajqmgabb.common.dto.PlayerUpdateDTO;
import org.junit.jupiter.api.Test;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

class MessageSerializerTest {

    private static byte[] serializeToBytes(NetworkMessage msg) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        MessageSerializer.serialize(msg, new DataOutputStream(baos));
        return baos.toByteArray();
    }

    private static NetworkMessage deserializeFromBytes(byte[] bytes) throws IOException {
        return MessageSerializer.deserialize(new DataInputStream(new ByteArrayInputStream(bytes)));
    }

    // -----------------------------------------------------------------------
    // PlayerInitDTO
    // -----------------------------------------------------------------------

    @Test
    void playerInitDtoRoundtrip() throws IOException {
        PlayerInitDTO original = new PlayerInitDTO(42, "Alice", 3, 1.5, 2.75, 100);
        byte[] bytes = serializeToBytes(original);
        NetworkMessage decoded = deserializeFromBytes(bytes);
        assertInstanceOf(PlayerInitDTO.class, decoded);
        PlayerInitDTO r = (PlayerInitDTO) decoded;
        assertEquals(42,    r.getId());
        assertEquals("Alice", r.getPseudo());
        assertEquals(3,     r.getSkinId());
        assertEquals(1.5,   r.getInitialX());
        assertEquals(2.75,  r.getInitialY());
        assertEquals(100,   r.getInitialHealth());
    }

    @Test
    void playerInitDtoFirstByteIsTypeOne() throws IOException {
        byte[] bytes = serializeToBytes(new PlayerInitDTO(1, "X", 0, 0, 0, 0));
        assertEquals(1, bytes[0] & 0xFF);
    }

    @Test
    void playerInitDtoWithZeroValues() throws IOException {
        PlayerInitDTO dto = new PlayerInitDTO(0, "", 0, 0.0, 0.0, 0);
        byte[] bytes = serializeToBytes(dto);
        PlayerInitDTO back = (PlayerInitDTO) deserializeFromBytes(bytes);
        assertEquals(0,  back.getId());
        assertEquals("", back.getPseudo());
        assertEquals(0,  back.getSkinId());
        assertEquals(0.0, back.getInitialX());
        assertEquals(0.0, back.getInitialY());
        assertEquals(0,  back.getInitialHealth());
    }

    // -----------------------------------------------------------------------
    // PlayerUpdateDTO
    // -----------------------------------------------------------------------

    @Test
    void playerUpdateDtoRoundtrip() throws IOException {
        PlayerUpdateDTO original = new PlayerUpdateDTO(7, 10.0, -3.5);
        byte[] bytes = serializeToBytes(original);
        NetworkMessage decoded = deserializeFromBytes(bytes);
        assertInstanceOf(PlayerUpdateDTO.class, decoded);
        PlayerUpdateDTO r = (PlayerUpdateDTO) decoded;
        assertEquals(7,    r.getId());
        assertEquals(10.0, r.getX());
        assertEquals(-3.5, r.getY());
    }

    @Test
    void playerUpdateDtoFirstByteIsTypeTwo() throws IOException {
        byte[] bytes = serializeToBytes(new PlayerUpdateDTO(1, 0, 0));
        assertEquals(2, bytes[0] & 0xFF);
    }

    @Test
    void playerUpdateDtoWithNegativeCoordinates() throws IOException {
        PlayerUpdateDTO dto = new PlayerUpdateDTO(99, -7.5, -0.125);
        PlayerUpdateDTO back = (PlayerUpdateDTO) deserializeFromBytes(serializeToBytes(dto));
        assertEquals(99,     back.getId());
        assertEquals(-7.5,   back.getX());
        assertEquals(-0.125, back.getY());
    }

    // -----------------------------------------------------------------------
    // Types inconnus → IOException
    // -----------------------------------------------------------------------

    @Test
    void deserializeUnknownTypeThrowsIOException() {
        byte[] badMessage = {99};
        assertThrows(IOException.class,
                () -> MessageSerializer.deserialize(
                        new DataInputStream(new ByteArrayInputStream(badMessage))));
    }

    @Test
    void serializeUnknownTypeThrowsIOException() {
        // Type 99 non géré dans le switch
        NetworkMessage unknown = () -> 99;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        assertThrows(IOException.class,
                () -> MessageSerializer.serialize(unknown, new DataOutputStream(baos)));
    }
}
