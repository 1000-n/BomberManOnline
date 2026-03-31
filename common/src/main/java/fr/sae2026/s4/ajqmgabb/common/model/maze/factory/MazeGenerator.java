package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

public interface MazeGenerator {

    /**
     * Génère un labyrinthe parfait (chaque cellule accessible depuis n'importe quelle autre).
     * La largeur et la hauteur doivent être impaires pour que la grille soit correctement formée.
     *
     * @param width  largeur en cellules (doit être impair)
     * @param height hauteur en cellules (doit être impair)
     * @param playerCount nombre de joueurs dans la partie (doit être superieur à 2)
     * @return un Maze prêt à l'emploi avec des spawn points placés
     */
    Maze create(int width, int height, int playerCount);
}
