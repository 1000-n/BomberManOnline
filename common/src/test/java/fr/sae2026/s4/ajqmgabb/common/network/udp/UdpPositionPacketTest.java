package fr.sae2026.s4.ajqmgabb.common.network.udp;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UdpPositionPacketTest {

    // -----------------------------------------------------------------------
    // Sérialisation / désérialisation positions
    // -----------------------------------------------------------------------

    @Test
    void roundtripPreservesFrameNumber() {
        Player p = new Player(1, 3, 7);
        byte[] data = UdpPositionPacket.serialize(42L, List.of(p));
        UdpPositionPacket pkt = UdpPositionPacket.deserialize(data, data.length);
        assertEquals(42L, pkt.frameNumber());
    }

    @Test
    void roundtripPreservesPlayerCount() {
        List<Player> players = List.of(
                new Player(1, 1, 1),
                new Player(2, 5, 5),
                new Player(3, 9, 9)
        );
        byte[] data = UdpPositionPacket.serialize(0L, players);
        UdpPositionPacket pkt = UdpPositionPacket.deserialize(data, data.length);
        assertEquals(3, pkt.positions().length);
    }

    @Test
    void roundtripPreservesPlayerPositions() {
        Player p1 = new Player(10, 4, 6);
        Player p2 = new Player(20, 8, 2);
        byte[] data = UdpPositionPacket.serialize(1L, List.of(p1, p2));
        UdpPositionPacket pkt = UdpPositionPacket.deserialize(data, data.length);

        assertEquals(10, pkt.positions()[0].id());
        assertEquals(4,  pkt.positions()[0].x());
        assertEquals(6,  pkt.positions()[0].y());

        assertEquals(20, pkt.positions()[1].id());
        assertEquals(8,  pkt.positions()[1].x());
        assertEquals(2,  pkt.positions()[1].y());
    }

    @Test
    void emptyPlayerListProducesMinimalPacket() {
        byte[] data = UdpPositionPacket.serialize(99L, List.of());
        assertEquals(9, data.length); // 8 (long) + 1 (byte count=0)
        UdpPositionPacket pkt = UdpPositionPacket.deserialize(data, data.length);
        assertEquals(99L, pkt.frameNumber());
        assertEquals(0,   pkt.positions().length);
    }

    @Test
    void packetSizeIsCorrectForFourPlayers() {
        List<Player> players = List.of(
                new Player(1, 0, 0), new Player(2, 1, 1),
                new Player(3, 2, 2), new Player(4, 3, 3)
        );
        byte[] data = UdpPositionPacket.serialize(0L, players);
        assertEquals(9 + 12 * 4, data.length); // 57 octets
    }

    @Test
    void largeFrameNumberRoundtrip() {
        long bigFrame = Long.MAX_VALUE - 1;
        byte[] data = UdpPositionPacket.serialize(bigFrame, List.of());
        UdpPositionPacket pkt = UdpPositionPacket.deserialize(data, data.length);
        assertEquals(bigFrame, pkt.frameNumber());
    }

    // -----------------------------------------------------------------------
    // Paquet d'enregistrement client → serveur
    // -----------------------------------------------------------------------

    @Test
    void registrationRoundtripPreservesClientId() {
        int clientId = 42;
        byte[] data = UdpPositionPacket.serializeRegistration(clientId);
        assertEquals(4, data.length);
        assertEquals(clientId, UdpPositionPacket.deserializeRegistration(data));
    }

    @Test
    void registrationWithNegativeId() {
        int clientId = -7;
        byte[] data = UdpPositionPacket.serializeRegistration(clientId);
        assertEquals(clientId, UdpPositionPacket.deserializeRegistration(data));
    }

    @Test
    void playerPosRecordAccessors() {
        UdpPositionPacket.PlayerPos pos = new UdpPositionPacket.PlayerPos(5, 10, 15);
        assertEquals(5,  pos.id());
        assertEquals(10, pos.x());
        assertEquals(15, pos.y());
    }
}
