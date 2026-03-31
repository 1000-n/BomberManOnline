package fr.sae2026.s4.ajqmgabb.common.model.maze;


import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Maze {

    private final int width;
    private final int height;
    private final Cell[][] cells;

    public Maze(int width, int height) {
        this.width = width;
        this.height = height;
        this.cells = new Cell[width][height];
        for (int x = 0; x < width; x++)
            for (int y = 0; y < height; y++){
                if(!isBorder(x,y)){
                    Random r = new Random();
                    // 1 chance sur 3 que le mur soit destructible pour avoir environ 1/3 de murs destructibles
                    if((r.nextInt() % 3) == 0){
                        cells[x][y] = new Cell(x, y, CellType.DESTRUCTIBLE_WALL);
                    }
                    else cells[x][y] = new Cell(x, y, CellType.WALL);

                }
                else cells[x][y] = new Cell(x, y, CellType.WALL);
            }
    }

    private boolean isBorder(int x, int y) {
        return (x == 0 || y == 0 || x == width - 1 || y == width -1);
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }

    public Cell getCell(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height)
            throw new IllegalArgumentException("Coordonnées hors limites : " + x + "," + y);
        return cells[x][y];
    }

    public boolean isWall(int x, int y) {
        return getCell(x, y).getType() == CellType.WALL;
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    /** Retourne toutes les cellules de type SPAWN. */
    public List<Cell> getSpawnPoints() {
        List<Cell> spawns = new ArrayList<>();
        for (int x = 0; x < width; x++)
            for (int y = 0; y < height; y++)
                if (cells[x][y].getType() == CellType.SPAWN)
                    spawns.add(cells[x][y]);
        return spawns;
    }

    /** Affichage console pour debug. */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                switch (cells[x][y].getType()) {
                    case WALL              -> sb.append("█");
                    case FLOOR             -> sb.append(" ");
                    case DESTRUCTIBLE_WALL -> sb.append("░");
                    case SPAWN             -> sb.append("S");
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}