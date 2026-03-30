package fr.sae2026.s4.ajqmgabb.common.maze;

/** Algorithmes disponibles pour la génération de labyrinthe parfait. */
public enum AlgorithmType {
    /** Exploration exhaustive (DFS récursif/itératif). */
    DFS,
    /** Fusion aléatoire de chemin (Kruskal / Union-Find). */
    KRUSKAL
}
