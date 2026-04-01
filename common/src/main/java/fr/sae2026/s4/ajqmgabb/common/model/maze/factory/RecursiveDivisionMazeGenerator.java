package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.Random;

/**
 * Génère un labyrinthe parfait par division récursive.
 *
 * Principe :
 *  - La grille démarre entièrement ouverte (toutes les cellules et couloirs en FLOOR).
 *  - On divise récursivement l'espace en deux sous-régions par un mur horizontal
 *    ou vertical, en laissant un unique passage aléatoire dans chaque mur.
 *  - Produit des labyrinthes avec une structure "salles reliées par un couloir",
 *    très reconnaissable et très différente du DFS (serpentin) et de Prim (étoilé).
 *
 * Coordonnées :
 *  - Les cellules logiques sont aux positions impaires : cellule (cx,cy) → grille (2cx+1, 2cy+1).
 *  - Les couloirs gauche-droite sont à x pair, y impair : (2cx+2, 2cy+1).
 *  - Les couloirs haut-bas sont à x impair, y pair   : (2cx+1, 2cy+2).
 *  - Les piliers (x pair, y pair) restent toujours WALL.
 */
public class RecursiveDivisionMazeGenerator implements MazeGenerator {

    private final Random random;

    public RecursiveDivisionMazeGenerator()          { this.random = new Random(); }
    public RecursiveDivisionMazeGenerator(long seed) { this.random = new Random(seed); }

    @Override
    public Maze create(int width, int height, int playerCount) {
        int w = toOdd(width);
        int h = toOdd(height);
        Maze maze = new Maze(w, h); // tout WALL par défaut

        int cellCols = (w - 1) / 2;
        int cellRows = (h - 1) / 2;

        // Ouvrir toutes les cellules (x impair, y impair)
        for (int cx = 0; cx < cellCols; cx++)
            for (int cy = 0; cy < cellRows; cy++)
                maze.getCell(toGrid(cx), toGrid(cy)).setType(CellType.FLOOR);

        // Ouvrir tous les couloirs gauche-droite (x pair, y impair)
        for (int cx = 0; cx < cellCols - 1; cx++)
            for (int cy = 0; cy < cellRows; cy++)
                maze.getCell(toGrid(cx) + 1, toGrid(cy)).setType(CellType.FLOOR);

        // Ouvrir tous les couloirs haut-bas (x impair, y pair)
        for (int cx = 0; cx < cellCols; cx++)
            for (int cy = 0; cy < cellRows - 1; cy++)
                maze.getCell(toGrid(cx), toGrid(cy) + 1).setType(CellType.FLOOR);

        // Les piliers (x pair, y pair) restent WALL — jamais touchés

        divide(maze, 0, 0, cellCols - 1, cellRows - 1);

        SpawnMaker.place(maze, playerCount);
        return maze;
    }

    // -----------------------------------------------------------------------
    // Division récursive
    // -----------------------------------------------------------------------

    /**
     * Divise la région de cellules [cx1,cy1]→[cx2,cy2].
     * cx, cy sont des indices de cellules (0-based), pas des coordonnées de grille.
     */
    private void divide(Maze maze, int cx1, int cy1, int cx2, int cy2) {
        int cols = cx2 - cx1 + 1; // nb de colonnes de cellules
        int rows = cy2 - cy1 + 1; // nb de rangées de cellules

        if (cols < 2 && rows < 2) return; // cellule isolée, rien à diviser

        // Favoriser la division de la dimension la plus grande (évite les bandes très étroites)
        boolean horizontal;
        if (cols < 2)      horizontal = true;
        else if (rows < 2) horizontal = false;
        else               horizontal = random.nextInt(rows + cols) < rows;

        if (horizontal) {
            // Mur horizontal entre les rangées wy et wy+1  (wy ∈ [cy1, cy2-1])
            int wy = cy1 + random.nextInt(rows - 1);
            // Passage : une colonne restée ouverte  (px ∈ [cx1, cx2])
            int px = cx1 + random.nextInt(cols);

            // Fermer tous les couloirs verticaux entre wy et wy+1, sauf le passage
            for (int cx = cx1; cx <= cx2; cx++) {
                if (cx != px) {
                    // Couloir entre cellule (cx, wy) et (cx, wy+1) → grille (2cx+1, 2wy+2)
                    maze.getCell(toGrid(cx), toGrid(wy) + 1).setType(CellType.WALL);
                }
            }

            divide(maze, cx1, cy1,    cx2, wy);
            divide(maze, cx1, wy + 1, cx2, cy2);

        } else {
            // Mur vertical entre les colonnes wx et wx+1  (wx ∈ [cx1, cx2-1])
            int wx = cx1 + random.nextInt(cols - 1);
            // Passage : une rangée restée ouverte  (py ∈ [cy1, cy2])
            int py = cy1 + random.nextInt(rows);

            // Fermer tous les couloirs horizontaux entre wx et wx+1, sauf le passage
            for (int cy = cy1; cy <= cy2; cy++) {
                if (cy != py) {
                    // Couloir entre cellule (wx, cy) et (wx+1, cy) → grille (2wx+2, 2cy+1)
                    maze.getCell(toGrid(wx) + 1, toGrid(cy)).setType(CellType.WALL);
                }
            }

            divide(maze, cx1,    cy1, wx, cy2);
            divide(maze, wx + 1, cy1, cx2, cy2);
        }
    }

    // -----------------------------------------------------------------------
    // Utilitaires
    // -----------------------------------------------------------------------

    /** Convertit un indice de cellule en coordonnée de grille (toujours impaire). */
    private static int toGrid(int i) { return 2 * i + 1; }

    private static int toOdd(int n) { return n % 2 == 0 ? n + 1 : n; }
}
