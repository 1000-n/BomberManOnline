package fr.sae2026.s4.ajqmgabb.common.serializer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Smoke test : vérifie que TestSerializer.main() s'exécute sans exception
 * et que la classe est instanciable (couvre le constructeur implicite).
 */
class TestSerializerSmokeTest {

    @Test
    void mainMethodDoesNotThrow() {
        assertDoesNotThrow(() -> TestSerializer.main(new String[0]));
    }

    @Test
    void testSerializerInstantiable() {
        assertDoesNotThrow(() -> new TestSerializer());
    }
}
