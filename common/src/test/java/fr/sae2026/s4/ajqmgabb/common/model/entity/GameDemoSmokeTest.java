package fr.sae2026.s4.ajqmgabb.common.model.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Smoke test : vérifie que GameDemo.main() s'exécute sans exception.
 * Couvre le code de démonstration sans tester chaque assertion individuellement.
 */
class GameDemoSmokeTest {

    @Test
    void mainMethodDoesNotThrow() {
        assertDoesNotThrow(() -> GameDemo.main(new String[0]));
    }

    @Test
    void gameDemoInstantiable() {
        assertDoesNotThrow(() -> new GameDemo());
    }
}
