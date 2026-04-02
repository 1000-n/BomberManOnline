package fr.sae2026.s4.ajqmgabb.server.network;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires de UdpGameBroadcaster.
 *
 * Les méthodes qui ouvrent un vrai socket (start, listenForRegistrations)
 * ne sont pas testées ici pour rester sans réseau.
 * On vérifie uniquement les comportements sur socket null.
 */
class UdpGameBroadcasterTest {

    // -----------------------------------------------------------------------
    // Constructeur
    // -----------------------------------------------------------------------

    @Test
    void constructorDoesNotOpenSocket() {
        assertDoesNotThrow(() -> new UdpGameBroadcaster(0));
    }

    // -----------------------------------------------------------------------
    // stop() — socket null (non démarré) : condition false → no-op
    // -----------------------------------------------------------------------

    @Test
    void stopWithNullSocketIsNoOp() {
        UdpGameBroadcaster b = new UdpGameBroadcaster(0);
        assertDoesNotThrow(b::stop);
    }

    // -----------------------------------------------------------------------
    // broadcast() — socket null → retour immédiat (early return L71)
    // -----------------------------------------------------------------------

    @Test
    void broadcastWithNullSocketReturnsImmediately() {
        UdpGameBroadcaster b = new UdpGameBroadcaster(0);
        Player p = new Player(1, 1, 1);
        // socket == null → condition true → return immédiatement
        assertDoesNotThrow(() -> b.broadcast(1L, List.of(p)));
    }

    @Test
    void broadcastWithEmptyPlayerListDoesNotThrow() {
        UdpGameBroadcaster b = new UdpGameBroadcaster(0);
        assertDoesNotThrow(() -> b.broadcast(42L, List.of()));
    }
}
