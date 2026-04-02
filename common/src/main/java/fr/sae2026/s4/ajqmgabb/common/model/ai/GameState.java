package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Snapshot of the game state passed to AI strategies each tick.
 * <p>
 * Contains everything an AI needs to make a decision: the maze layout,
 * the list of players, and the list of active bombs.
 * </p>
 */
public class GameState {

    /**
     * Typed representation of an active bomb, used by AI strategies
     * to assess blast threat without exposing the full {@link Bomb} entity.
     *
     * @param x     the X coordinate of the bomb
     * @param y     the Y coordinate of the bomb
     * @param range the blast radius of the bomb
     */
    public record BombInfo(int x, int y, int range) {}

    /** The current maze layout. */
    private final Maze maze;

    /** All players currently in the game (alive or dead). */
    private final List<Player> players;

    /** All bombs currently on the map (active or exploded). */
    private final List<Bomb> bombs;

    /**
     * Constructs a new {@code GameState} snapshot.
     *
     * @param maze    the current maze
     * @param players all players in the game
     * @param bombs   all bombs on the map
     */
    public GameState(Maze maze, List<Player> players, List<Bomb> bombs) {
        this.maze    = maze;
        this.players = players;
        this.bombs   = bombs;
    }

    /**
     * Returns all living players except {@code self}.
     *
     * @param self the player to exclude
     * @return a list of alive enemy players
     */
    public List<Player> getEnemies(Player self) {
        return players.stream()
                .filter(p -> p != self && p.isAlive())
                .collect(Collectors.toList());
    }

    /**
     * Returns all bombs that have not yet exploded, as {@link BombInfo} records.
     *
     * @return a list of active bomb snapshots
     */
    public List<BombInfo> getActiveBombs() {
        return bombs.stream()
                .filter(b -> !b.hasExploded())
                .map(b -> new BombInfo(b.getX(), b.getY(), b.getRange()))
                .toList();
    }

    /**
     * Returns whether the cell {@code (x, y)} is passable, considering walls and bombs.
     * Does not account for player occupancy.
     *
     * @param x the X coordinate
     * @param y the Y coordinate
     * @return {@code true} if the cell is within bounds, not a wall, and not occupied by an active bomb
     */
    public boolean isPassable(int x, int y) {
        if (!maze.getCell(x, y).isPassable()) return false;
        for (Bomb b : bombs) {
            if (!b.hasExploded() && b.getX() == x && b.getY() == y) return false;
        }
        return true;
    }

    /**
     * Returns whether the cell {@code (x, y)} is passable, also checking for player collisions.
     * {@code self} is excluded from the collision check to prevent the AI from blocking itself.
     * <p>
     * This variant should be used in BFS for intermediate cells, not the target cell,
     * as the target may be occupied by an enemy.
     * </p>
     *
     * @param x    the X coordinate
     * @param y    the Y coordinate
     * @param self the player to ignore in the collision check
     * @return {@code true} if the cell is passable and not occupied by another living player
     */
    public boolean isPassable(int x, int y, Player self) {
        if (!isPassable(x, y)) return false;
        for (Player p : players) {
            if (p != self && p.isAlive() && p.getX() == x && p.getY() == y) return false;
        }
        return true;
    }

    /**
     * @return the current maze
     */
    public Maze getMaze() { return maze; }

    /**
     * @return all players in the game
     */
    public List<Player> getPlayers() { return players; }


}