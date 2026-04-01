package fr.sae2026.s4.ajqmgabb.common.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerInitDTOTest {

    @Test
    void constructorStoresAllFields() {
        PlayerInitDTO dto = new PlayerInitDTO(7, "Alice", 2, 3.5, 4.0, 5);
        assertEquals(7,       dto.getId());
        assertEquals("Alice", dto.getPseudo());
        assertEquals(2,       dto.getSkinId());
        assertEquals(3.5,     dto.getInitialX());
        assertEquals(4.0,     dto.getInitialY());
        assertEquals(5,       dto.getInitialHealth());
    }

    @Test
    void getTypeReturnsOne() {
        PlayerInitDTO dto = new PlayerInitDTO(1, "Bob", 0, 0, 0, 3);
        assertEquals(1, dto.getType());
    }

    @Test
    void implementsNetworkMessage() {
        PlayerInitDTO dto = new PlayerInitDTO(1, "X", 0, 0, 0, 1);
        assertInstanceOf(NetworkMessage.class, dto);
    }

    @Test
    void zeroValuesArePreserved() {
        PlayerInitDTO dto = new PlayerInitDTO(0, "", 0, 0.0, 0.0, 0);
        assertEquals(0,  dto.getId());
        assertEquals("", dto.getPseudo());
        assertEquals(0,  dto.getSkinId());
        assertEquals(0.0, dto.getInitialX());
        assertEquals(0.0, dto.getInitialY());
        assertEquals(0,  dto.getInitialHealth());
    }
}
