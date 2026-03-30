package fr.sae2026.s4.ajqmgabb.common.model;

public enum CellType {
    FLOOR,         // case vide, traversable
    WALL,          // mur indestructible
    DESTRUCTIBLE,  // mur destructible (extension)
    SPAWN          // point d'apparition d'un joueur
}
