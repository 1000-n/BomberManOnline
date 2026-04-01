package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.List;

public class Bomb {

    public static final long DEFAULT_FUSE_MS     = 3000L;
    public static final long DEFAULT_RECHARGE_MS = 1000L;

    private final int x;
    private final int y;
    private final Player owner;
    private final int range;
    private final long placedAt;
    private final long fuseDurationMs;
    private boolean exploded;

    public Bomb(int x, int y, Player owner, int range, long nowMs) {
        this(x, y, owner, range, nowMs, DEFAULT_FUSE_MS);
    }

    public Bomb(int x, int y, Player owner, int range, long nowMs, long fuseDurationMs) {
        this.x = x; this.y = y; this.owner = owner;
        this.range = range; this.placedAt = nowMs;
        this.fuseDurationMs = fuseDurationMs; this.exploded = false;
    }

    public Explosion update(long nowMs, Maze maze, List<Player> players) {
        if (exploded) return null;
        if (nowMs - placedAt >= fuseDurationMs) return explode(nowMs, maze, players);
        return null;
    }

    public Explosion triggerChain(long nowMs, Maze maze, List<Player> players) {
        if (exploded) return null;
        return explode(nowMs, maze, players);
    }

    private Explosion explode(long nowMs, Maze maze, List<Player> players) {
        exploded = true;
        List<int[]> cells = computeAffectedCells(maze);
        for (Player player : players) {
            if (!player.isAlive()) continue;
            for (int[] cell : cells) {
                if (cell[0] == player.getX() && cell[1] == player.getY()) {
                    player.takeDamage(1);
                    // Kill reward : le poseur gagne un emplacement de bombe
                    if (!player.isAlive() && player != owner) {
                        owner.addBombSlot();
                    }
                    break;
                }
            }
        }
        for (int[] cell : cells) {
            if (!maze.inBounds(cell[0], cell[1])) continue;
            var mazeCell = maze.getCell(cell[0], cell[1]);
            if (mazeCell.getType() == CellType.DESTRUCTIBLE_WALL) {
                mazeCell.setType(CellType.FLOOR);
            }
        }
        owner.scheduleBombRecharge(nowMs);
        return new Explosion(cells, nowMs, Explosion.DEFAULT_DURATION_MS);
    }

    private List<int[]> computeAffectedCells(Maze maze) {
        List<int[]> cells = new ArrayList<>();
        cells.add(new int[]{x, y});
        int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int[] dir : dirs) {
            for (int i = 1; i <= range; i++) {
                int nx = x + dir[0] * i;
                int ny = y + dir[1] * i;
                if (!maze.inBounds(nx, ny)) break;
                var cellType = maze.getCell(nx, ny).getType();
                if (cellType == CellType.WALL) break;
                cells.add(new int[]{nx, ny});
                if (cellType == CellType.DESTRUCTIBLE_WALL) break;
            }
        }
        return cells;
    }

    public boolean hasExploded()       { return exploded; }
    public int     getX()              { return x; }
    public int     getY()              { return y; }
    public Player  getOwner()          { return owner; }
    public int     getRange()          { return range; }
    public long    getPlacedAt()       { return placedAt; }
    public long    getFuseDurationMs() { return fuseDurationMs; }
}
