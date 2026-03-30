package fr.sae2026.s4.ajqmgabb.common.dto;

import java.io.Serializable;
import java.util.List;

/**
 * DTO snapshot de l'état du jeu, envoyé à chaque itération de la boucle de jeu.
 * Contient uniquement les données qui changent fréquemment.
 */
public record GameStateDTO(
        long frameNumber,
        List<PlayerDTO> players
) implements Serializable {}
