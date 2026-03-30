package model.factory;

import model.maze.Maze;

public interface MazeFactory {

    /**
     * Génère un labyrinthe parfait (chaque cellule accessible depuis n'importe quelle autre).
     * La largeur et la hauteur doivent être impaires pour que la grille soit correctement formée.
     *
     * @param width  largeur en cellules (doit être impair)
     * @param height hauteur en cellules (doit être impair)
     * @return un Maze prêt à l'emploi avec des spawn points placés
     */
    Maze create(int width, int height);
}
