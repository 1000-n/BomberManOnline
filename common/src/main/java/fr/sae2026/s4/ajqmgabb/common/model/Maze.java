package fr.sae2026.s4.ajqmgabb.common.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Labyrinthe parfait — chaque case accessible depuis n'importe quelle autre.
 * Généré via le pattern Fabrique ({@link fr.sae2026.s4.ajqmgabb.common.maze.MazeFactory}).
 * <p>
 * La grille physique est de taille (2*cols-1) x (2*rows-1) :
 * les cases logiques sont aux positions paires, les murs aux positions impaires.
 */
public class Maze implements Serializable {

    private final int width;   // largeur physique de la grille
    private final int height;  // hauteur physique de la grille
    private final Cell[][] grid;  // grid[row][col]

    public Maze(int width, int height) {
        this.width = width;
        this.height = height;
        this.grid = new Cell[height][width];
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                grid[row][col] = new Cell(col, row, CellType.WALL);
            }
        }
    }

    public Cell getCell(int col, int row) {
        return grid[row][col];
    }

    public void setCell(int col, int row, CellType type) {
        grid[row][col].setType(type);
    }

    /** Retourne toutes les cases traversables du labyrinthe. */
    public List<Cell> getWalkableCells() {
        List<Cell> result = new ArrayList<>();
        for (Cell[] row : grid) {
            for (Cell cell : row) {
                if (cell.isWalkable()) result.add(cell);
            }
        }
        return result;
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public Cell[][] getGrid() { return grid; }
}
