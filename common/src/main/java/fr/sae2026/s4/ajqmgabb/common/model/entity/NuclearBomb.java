package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a nuclear bomb — a powerful map-wide special weapon.
 * <p>
 * The bomb spawns near the center of the map and is triggered when a player
 * steps on it. A countdown of {@value #COUNTDOWN_MS} ms then starts.
 * Upon expiration, it destroys a circle covering approximately 40% of the map's
 * surface and instantly kills any player within the blast radius.
 * </p>
 * <p>
 * Lifecycle:
 * <ul>
 *   <li>{@link #tryActivate} — called each tick; starts the countdown if a player is on the cell.</li>
 *   <li>{@link #update} — called each tick; returns the affected cells when the explosion occurs, {@code null} otherwise.</li>
 * </ul>
 * </p>
 */
public class NuclearBomb {

    /** Delay in milliseconds between activation and explosion. */
    public static final long COUNTDOWN_MS = 5_000L;

    /** X coordinate of the bomb on the map. */
    private final int x, y;

    /** Timestamp in milliseconds at which the bomb was activated, or {@code -1} if not yet activated. */
    private long activatedAt = -1L;

    /** Whether this bomb has already exploded. */
    private boolean exploded = false;

    /**
     * Constructs a nuclear bomb at the given map coordinates.
     *
     * @param x the X coordinate
     * @param y the Y coordinate
     */
    public NuclearBomb(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Factory method that creates a nuclear bomb centered on the maze.
     *
     * @param maze the current maze
     * @return a new {@code NuclearBomb} positioned at the center of the maze
     */
    public static NuclearBomb spawnAtCenter(Maze maze) {
        return new NuclearBomb(maze.getWidth() / 2, maze.getHeight() / 2);
    }

    /**
     * Reconstructs a {@code NuclearBomb} on the client side from a server-side snapshot.
     * <p>
     * {@code activatedAt} is back-calculated so that {@link #getCountdownRemainingMs}
     * returns the correct remaining time based on the server's reported countdown.
     * </p>
     *
     * @param x                    the X coordinate of the bomb
     * @param y                    the Y coordinate of the bomb
     * @param activated            whether the countdown has already started on the server
     * @param countdownRemainingMs the remaining countdown time reported by the server, in milliseconds
     * @return a client-side {@code NuclearBomb} instance synchronised with the server state
     */
    public static NuclearBomb fromServerState(int x, int y, boolean activated, long countdownRemainingMs) {
        NuclearBomb nb = new NuclearBomb(x, y);
        if (activated) {
            long clientNow = System.nanoTime() / 1_000_000;
            nb.activatedAt = clientNow - (COUNTDOWN_MS - countdownRemainingMs);
        }
        return nb;
    }

    // -----------------------------------------------------------------------
    // Game logic
    // -----------------------------------------------------------------------

    /**
     * Starts the countdown if a living player is standing on the bomb's cell.
     * Has no effect if the bomb is already activated or has exploded.
     *
     * @param players the list of all players in the game
     * @param nowMs   the current game time in milliseconds
     */
    public void tryActivate(List<Player> players, long nowMs) {
        if (activatedAt >= 0 || exploded) return;
        for (Player p : players) {
            if (p.isAlive() && p.getX() == x && p.getY() == y) {
                activatedAt = nowMs;
                return;
            }
        }
    }

    /**
     * Updates the bomb state each game tick.
     * Triggers the explosion once the countdown has elapsed.
     *
     * @param nowMs   the current game time in milliseconds
     * @param maze    the current maze layout
     * @param players all players in the game
     * @return the list of affected cell coordinates if the explosion just occurred, or {@code null} otherwise
     */
    public List<int[]> update(long nowMs, Maze maze, List<Player> players) {
        if (exploded || activatedAt < 0) return null;
        if (nowMs - activatedAt < COUNTDOWN_MS) return null;
        exploded = true;
        return doExplode(maze, players);
    }

    /**
     * Executes the nuclear explosion: destroys destructible walls and kills all players
     * within a circular blast zone covering approximately 40% of the map surface.
     *
     * @param maze    the current maze layout
     * @param players all players in the game
     * @return the list of cell coordinates affected by the blast
     */
    private List<int[]> doExplode(Maze maze, List<Player> players) {
        int radius = computeRadius(maze.getWidth(), maze.getHeight());
        List<int[]> cells = new ArrayList<>();

        // Collect all cells within the circular blast radius and destroy destructible walls
        for (int cx = 0; cx < maze.getWidth(); cx++) {
            for (int cy = 0; cy < maze.getHeight(); cy++) {
                int dx = cx - x, dy = cy - y;
                if (dx * dx + dy * dy <= radius * radius) {
                    cells.add(new int[]{cx, cy});
                    if (maze.inBounds(cx, cy)) {
                        Cell cell = maze.getCell(cx, cy);
                        if (cell.getType() == CellType.DESTRUCTIBLE_WALL) {
                            cell.setType(CellType.FLOOR);
                        }
                    }
                }
            }
        }

        // Instantly kill any living player caught in the blast radius
        for (Player p : players) {
            if (!p.isAlive()) continue;
            int dx = p.getX() - x, dy = p.getY() - y;
            if (dx * dx + dy * dy <= radius * radius) {
                // Set HP directly to 0 to bypass invincibility frames and guarantee death
                p.setHp(0);
            }
        }

        return cells;
    }

    /**
     * Computes the blast radius in cells such that the circular area covers
     * approximately 40% of the map surface: {@code π·r² ≈ 0.4·W·H}.
     *
     * @param w the width of the maze in cells
     * @param h the height of the maze in cells
     * @return the computed blast radius
     */
    private int computeRadius(int w, int h) {
        return (int) Math.round(Math.sqrt(0.6 * w * h / Math.PI));
    }

    // -----------------------------------------------------------------------
    // Accessors
    // -----------------------------------------------------------------------

    /**
     * @return {@code true} if the countdown has been triggered
     */
    public boolean isActivated() { return activatedAt >= 0; }

    /**
     * @return {@code true} if this bomb has already exploded
     */
    public boolean hasExploded() { return exploded; }

    /**
     * @return the X coordinate of the bomb
     */
    public int getX() { return x; }

    /**
     * @return the Y coordinate of the bomb
     */
    public int getY() { return y; }

    /**
     * Returns the remaining time before the explosion.
     * Returns {@link #COUNTDOWN_MS} if the bomb has not yet been activated,
     * and {@code 0} after it has exploded.
     *
     * @param nowMs the current game time in milliseconds
     * @return the remaining countdown in milliseconds
     */
    public long getCountdownRemainingMs(long nowMs) {
        if (activatedAt < 0) return COUNTDOWN_MS;
        return Math.max(0, COUNTDOWN_MS - (nowMs - activatedAt));
    }
}
