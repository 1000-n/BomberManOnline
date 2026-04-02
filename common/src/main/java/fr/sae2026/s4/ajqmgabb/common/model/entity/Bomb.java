package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a bomb placed on the game map by a player.
 * <p>
 * A bomb detonates after its fuse duration expires, producing an {@link Explosion}
 * that damages players and destroys destructible walls within its range.
 * It can also be triggered early via chain reactions from adjacent explosions.
 * </p>
 * <p>
 * When a bomb kills an enemy, the owner is rewarded with an extra bomb slot.
 * After exploding, the owner's bomb recharge is scheduled automatically.
 * </p>
 */
public class Bomb {

    /** Default fuse duration in milliseconds before the bomb explodes. */
    public static final long DEFAULT_FUSE_MS     = 3000L;

    /** Default recharge delay in milliseconds before the owner recovers a bomb slot. */
    public static final long DEFAULT_RECHARGE_MS = 1000L;

    /** X coordinate of the bomb on the map. */
    private final int x;

    /** Y coordinate of the bomb on the map. */
    private final int y;

    /** The player who placed this bomb. */
    private final Player owner;

    /** Blast radius in cells (cardinal directions). */
    private final int range;

    /** Timestamp (ms) at which the bomb was placed. */
    private final long placedAt;

    /** Fuse duration in milliseconds before detonation. */
    private final long fuseDurationMs;

    /** Whether this bomb has already exploded. */
    private boolean exploded;

    /**
     * Constructs a bomb with the default fuse duration.
     *
     * @param x       the X coordinate on the map
     * @param y       the Y coordinate on the map
     * @param owner   the player who placed the bomb
     * @param range   the blast radius in cells
     * @param nowMs   the current game time in milliseconds
     */
    public Bomb(int x, int y, Player owner, int range, long nowMs) {
        this(x, y, owner, range, nowMs, DEFAULT_FUSE_MS);
    }

    /**
     * Constructs a bomb with a custom fuse duration.
     *
     * @param x              the X coordinate on the map
     * @param y              the Y coordinate on the map
     * @param owner          the player who placed the bomb
     * @param range          the blast radius in cells
     * @param nowMs          the current game time in milliseconds
     * @param fuseDurationMs the fuse duration in milliseconds before detonation
     */
    public Bomb(int x, int y, Player owner, int range, long nowMs, long fuseDurationMs) {
        this.x = x; this.y = y; this.owner = owner;
        this.range = range; this.placedAt = nowMs;
        this.fuseDurationMs = fuseDurationMs; this.exploded = false;
    }

    /**
     * Called every game tick to check whether the fuse has elapsed.
     * Triggers the explosion if the fuse duration has been reached.
     *
     * @param nowMs   the current game time in milliseconds
     * @param maze    the current maze layout
     * @param players all players in the game
     * @return an {@link Explosion} if the bomb just detonated, or {@code null} otherwise
     */
    public Explosion update(long nowMs, Maze maze, List<Player> players) {
        if (exploded) return null;
        if (nowMs - placedAt >= fuseDurationMs) return explode(nowMs, maze, players);
        return null;
    }

    /**
     * Triggers this bomb immediately as part of a chain reaction.
     * Has no effect if the bomb has already exploded.
     *
     * @param nowMs   the current game time in milliseconds
     * @param maze    the current maze layout
     * @param players all players in the game
     * @return an {@link Explosion} if the bomb detonated, or {@code null} if already exploded
     */
    public Explosion triggerChain(long nowMs, Maze maze, List<Player> players) {
        if (exploded) return null;
        return explode(nowMs, maze, players);
    }

    /**
     * Executes the explosion: marks the bomb as exploded, damages players in the blast zone,
     * destroys destructible walls, and schedules the owner's bomb recharge.
     *
     * @param nowMs   the current game time in milliseconds
     * @param maze    the current maze layout
     * @param players all players in the game
     * @return the resulting {@link Explosion} object
     */
    private Explosion explode(long nowMs, Maze maze, List<Player> players) {
        exploded = true;
        List<int[]> cells = computeAffectedCells(maze);

        // Damage any living player standing on an affected cell
        for (Player player : players) {
            if (!player.isAlive()) continue;
            for (int[] cell : cells) {
                if (cell[0] == player.getX() && cell[1] == player.getY()) {
                    player.takeDamage(1);
                    // Kill reward: the owner gains an extra bomb slot when they eliminate an enemy
                    if (!player.isAlive() && player != owner) {
                        owner.addBombSlot();
                    }
                    break;
                }
            }
        }

        // Destroy any destructible walls caught in the blast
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

    /**
     * Computes the list of cells affected by this bomb's explosion.
     * <p>
     * Starting from the bomb's position, the blast spreads outward in the four
     * cardinal directions up to {@link #range} cells. Propagation stops when:
     * <ul>
     *   <li>the map boundary is reached,</li>
     *   <li>an indestructible wall is encountered (excluded from the blast),</li>
     *   <li>a destructible wall is encountered (included, then stops).</li>
     * </ul>
     * </p>
     *
     * @param maze the current maze layout
     * @return the list of affected cell coordinates as {@code [x, y]} arrays
     */
    private List<int[]> computeAffectedCells(Maze maze) {
        List<int[]> cells = new ArrayList<>();
        cells.add(new int[]{x, y}); // the bomb's own cell is always affected

        int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}}; // up, down, left, right
        for (int[] dir : dirs) {
            for (int i = 1; i <= range; i++) {
                int nx = x + dir[0] * i;
                int ny = y + dir[1] * i;
                if (!maze.inBounds(nx, ny)) break; // out of bounds: stop this direction
                var cellType = maze.getCell(nx, ny).getType();
                if (cellType == CellType.WALL) break; // solid wall: blocked, not affected
                cells.add(new int[]{nx, ny});
                if (cellType == CellType.DESTRUCTIBLE_WALL) break; // destructible wall: affected, then stops
            }
        }
        return cells;
    }

    /**
     * @return {@code true} if this bomb has already exploded
     */
    public boolean hasExploded()       { return exploded; }

    /**
     * @return the X coordinate of the bomb
     */
    public int     getX()              { return x; }

    /**
     * @return the Y coordinate of the bomb
     */
    public int     getY()              { return y; }

    /**
     * @return the player who placed this bomb
     */
    public Player  getOwner()          { return owner; }

    /**
     * @return the blast radius of this bomb in cells
     */
    public int     getRange()          { return range; }

    /**
     * @return the timestamp in milliseconds at which this bomb was placed
     */
    public long    getPlacedAt()       { return placedAt; }

    /**
     * @return the fuse duration in milliseconds before this bomb detonates
     */
    public long    getFuseDurationMs() { return fuseDurationMs; }
}