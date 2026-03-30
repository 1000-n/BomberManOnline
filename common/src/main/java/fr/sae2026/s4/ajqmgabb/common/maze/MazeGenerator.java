package fr.sae2026.s4.ajqmgabb.common.maze;

import fr.sae2026.s4.ajqmgabb.common.model.Maze;

/**
 * Interface de génération de labyrinthe parfait.
 * Utilisée par le pattern Fabrique ({@link MazeFactory}).
 *
 * <p>Un labyrinthe est dit "parfait" si chaque case est accessible
 * depuis n'importe quelle autre case (pas de zone isolée, pas de cycle).</p>
 *
 * @param logicalCols nombre de colonnes logiques (cases traversables)
 * @param logicalRows nombre de lignes logiques (cases traversables)
 */
public interface MazeGenerator {
    /**
     * Génère un labyrinthe parfait.
     *
     * @param logicalCols colonnes de cases jouables (la grille physique aura 2*cols-1 de large)
     * @param logicalRows lignes de cases jouables (la grille physique aura 2*rows-1 de haut)
     * @return le labyrinthe généré
     */
    Maze generate(int logicalCols, int logicalRows);
}
