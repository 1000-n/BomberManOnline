package fr.sae2026.s4.ajqmgabb.common.dto;

import fr.sae2026.s4.ajqmgabb.common.model.Maze;
import fr.sae2026.s4.ajqmgabb.common.model.Player;

import java.io.Serializable;
import java.util.List;

/**
 * DTO complet envoyé au démarrage de la partie.
 * Contient toutes les données nécessaires à l'initialisation côté client.
 */
public record GameInitDTO(
        int localPlayerId,     // l'id du joueur qui reçoit ce message
        Maze maze,
        List<Player> players,
        int cellSizePx         // taille d'une case en pixels (pour l'affichage)
) implements Serializable {}
