package fr.sae2026.s4.ajqmgabb.common.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerUpdateDTOTest {

    @Test
    void constructorStoresAllFields() {
        PlayerUpdateDTO dto = new PlayerUpdateDTO(3, 7.5, 2.25);
        assertEquals(3,    dto.getId());
        assertEquals(7.5,  dto.getX());
        assertEquals(2.25, dto.getY());
    }

    @Test
    void getTypeReturnsTwo() {
        PlayerUpdateDTO dto = new PlayerUpdateDTO(1, 0, 0);
        assertEquals(2, dto.getType());
    }

    @Test
    void implementsNetworkMessage() {
        PlayerUpdateDTO dto = new PlayerUpdateDTO(1, 0, 0);
        assertInstanceOf(NetworkMessage.class, dto);
    }

    @Test
    void differentIdThanInitDTO() {
        // getType() de PlayerUpdateDTO (2) != getType() de PlayerInitDTO (1)
        PlayerUpdateDTO update = new PlayerUpdateDTO(1, 0, 0);
        PlayerInitDTO   init   = new PlayerInitDTO(1, "X", 0, 0, 0, 1);
        assertNotEquals(init.getType(), update.getType());
    }

    @Test
    void negativeCoordinatesArePreserved() {
        PlayerUpdateDTO dto = new PlayerUpdateDTO(99, -1.5, -3.0);
        assertEquals(-1.5, dto.getX());
        assertEquals(-3.0, dto.getY());
    }
}
