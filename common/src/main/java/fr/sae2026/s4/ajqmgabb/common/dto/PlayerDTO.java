package fr.sae2026.s4.ajqmgabb.common.dto;

import java.io.Serializable;

/**
 * DTO léger pour les mises à jour de position d'un joueur pendant la partie.
 * Minimise la bande passante : seul l'essentiel est transmis.
 */
public record PlayerDTO(int id, int x, int y, int hp, boolean alive) implements Serializable {}
