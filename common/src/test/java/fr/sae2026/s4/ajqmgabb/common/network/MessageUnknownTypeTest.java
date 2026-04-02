package fr.sae2026.s4.ajqmgabb.common.network;

import org.junit.jupiter.api.Test;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

class MessageUnknownTypeTest {

    @Test
    void readFromThrowsIOExceptionForUnknownTypeId() throws IOException {
        // typeId = 255 → bien au-delà de MessageType.values().length → IOException
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        dos.writeByte(255);
        dos.flush();

        DataInputStream dis = new DataInputStream(
                new ByteArrayInputStream(baos.toByteArray()));

        assertThrows(IOException.class, () -> Message.readFrom(dis),
                "Un typeId inconnu doit lever IOException");
    }
}
