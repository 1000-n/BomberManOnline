package fr.sae2026.s4.ajqmgabb.common.dto;

import java.io.Serializable;

/**
 * DTO léger représentant un salon dans la liste des salons disponibles.
 * Seules les informations nécessaires à l'affichage sont transportées.
 */
public record LobbyInfoDTO(
        int id,
        String name,
        int playerCount,
        int maxPlayers,
        LobbyState state
) implements Serializable {

    public enum LobbyState { PENDING, STARTED, FULL }
}
