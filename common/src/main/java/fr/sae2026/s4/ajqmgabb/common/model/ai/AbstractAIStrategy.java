package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.function.LongPredicate;

/**
 * Abstract base class for all AI strategies in the game.
 * <p>
 * Implements the <b>Template Method</b> design pattern: {@link #computeAction} defines
 * the overall decision-making structure, while subclasses override {@link #handleNormal}
 * to implement their specific behaviour.
 * </p>
 * <p>
 * Provides reusable BFS-based navigation primitives ({@link #bfsFind}, {@link #bfsMap})
 * and a set of shared utility methods (danger detection, line-of-sight, escape check, etc.)
 * that all concrete strategies can use.
 * </p>
 */
public abstract class AbstractAIStrategy implements AIStrategy {

    /**
     * The four cardinal movement actions, used as the direction set in BFS traversals.
     */
    protected static final List<Action> MOVES = List.of(
            Action.MOVE_UP, Action.MOVE_DOWN, Action.MOVE_LEFT, Action.MOVE_RIGHT);

    /** Shared random number generator used to break ties and shuffle directions. */
    protected static final Random RNG = new Random();

    // -----------------------------------------------------------------------
    // Template Method
    // -----------------------------------------------------------------------

    /** The last move chosen by this AI, used to detect and break back-and-forth oscillations. */
    private Action lastMove = Action.IDLE;

    /**
     * Computes the next action for the AI player using the Template Method pattern.
     * <ol>
     *   <li>If the AI is currently in danger (bomb threat), delegate to {@link #handleDanger}.</li>
     *   <li>Otherwise, delegate to the strategy-specific {@link #handleNormal}.</li>
     *   <li>If no meaningful action was found and enemies exist, fall back to approaching the nearest one.</li>
     *   <li>Finally, apply the anti-oscillation filter {@link #breakReversal}.</li>
     * </ol>
     *
     * @param self  the AI-controlled player
     * @param state the current game state snapshot
     * @return the action the AI should perform this tick
     */
    @Override
    public final Action computeAction(Player self, GameState state) {
        if (isInDanger(self, state)) {
            Action action = handleDanger(self, state);
            lastMove = action;
            return action;
        }
        Action action = handleNormal(self, state);
        // If the strategy returned nothing useful but there are enemies, try to close the gap
        if (action == Action.IDLE && !state.getEnemies(self).isEmpty()) {
            action = approachNearestOrRandom(self, state);
        }
        action = breakReversal(action, self, state);
        lastMove = action;
        return action;
    }

    /**
     * Prevents oscillation: if the chosen action is the exact reverse of the last move,
     * tries a random alternative free direction instead.
     * Still allows the U-turn if the AI is in a dead end.
     * <p>
     * Directions are shuffled to avoid always preferring the same alternative,
     * making the AI's movement less predictable.
     * </p>
     *
     * @param action the action about to be executed
     * @param self   the AI-controlled player
     * @param state  the current game state
     * @return the original action, or an alternative if a reversal was detected
     */
    private Action breakReversal(Action action, Player self, GameState state) {
        if (!isMove(action) || !isMove(lastMove)) return action;
        if (action != opposite(lastMove)) return action;
        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);
        for (Action alt : dirs) {
            if (alt != action && canMove(self, alt, state)) return alt;
        }
        return action; // dead end: forced U-turn
    }

    /**
     * Returns whether the given action is a directional move.
     *
     * @param a the action to test
     * @return {@code true} if {@code a} is one of the four cardinal moves
     */
    private static boolean isMove(Action a) {
        return a == Action.MOVE_UP || a == Action.MOVE_DOWN
                || a == Action.MOVE_LEFT || a == Action.MOVE_RIGHT;
    }

    /**
     * Returns the action that is the exact opposite of the given movement.
     *
     * @param a a cardinal movement action
     * @return the reverse direction, or {@link Action#IDLE} for non-movement actions
     */
    private static Action opposite(Action a) {
        return switch (a) {
            case MOVE_UP    -> Action.MOVE_DOWN;
            case MOVE_DOWN  -> Action.MOVE_UP;
            case MOVE_LEFT  -> Action.MOVE_RIGHT;
            case MOVE_RIGHT -> Action.MOVE_LEFT;
            default         -> Action.IDLE;
        };
    }

    /**
     * Fallback: tries to approach the nearest enemy via BFS.
     * If the path is blocked, picks a random free direction.
     * Prevents the AI from freezing at an equilibrium point.
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return the first action toward the nearest enemy, a random free move, or IDLE
     */
    private Action approachNearestOrRandom(Player self, GameState state) {
        Player target = nearest(self, state.getEnemies(self));
        if (target != null) {
            Action a = bfsToward(self, target.getX(), target.getY(), state);
            if (a != Action.IDLE) return a;
        }
        // BFS path is blocked — pick any passable direction at random
        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);
        for (Action a : dirs) {
            if (canMove(self, a, state)) return a;
        }
        return Action.IDLE;
    }

    /**
     * Called when a bomb threatens the player.
     * Default implementation: BFS toward the nearest safe cell.
     * Subclasses may override this for bolder or more nuanced escape behaviour.
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return the action that moves the AI away from danger
     */
    protected Action handleDanger(Player self, GameState state) {
        return fleeBombs(self, state);
    }

    /**
     * Called when no immediate danger is detected.
     * Subclasses must implement their unique strategy here (aggressive, defensive, etc.).
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return the action chosen by this strategy, or {@link Action#IDLE} if undecided
     */
    protected abstract Action handleNormal(Player self, GameState state);

    // -----------------------------------------------------------------------
    // BFS
    // -----------------------------------------------------------------------

    /**
     * Passability predicate used as a lambda in BFS calls.
     * Returns {@code true} if a cell at {@code (x, y)} can be entered.
     */
    @FunctionalInterface
    protected interface Passable { boolean test(int x, int y); }

    /**
     * BFS from {@code self}'s position.
     * Returns the first action toward the closest cell satisfying {@code goal}
     * (BFS order = ascending distance). Returns IDLE if unreachable.
     * The start cell itself cannot be the target.
     * <p>
     * Cells are encoded as {@code long} keys via {@link #encode} to avoid allocating
     * Point objects and allow O(1) visited checks. The first action from the start cell
     * is stored alongside each reachable cell, so no path reconstruction is needed
     * when the goal is found. Directions are shuffled once to randomise tie-breaking.
     * </p>
     *
     * @param self     the AI-controlled player (BFS origin)
     * @param passable predicate deciding whether a cell can be traversed
     * @param goal     predicate deciding whether an encoded cell key is the target
     * @return the first action toward the closest goal cell, or {@link Action#IDLE}
     */
    protected Action bfsFind(Player self, Passable passable, LongPredicate goal) {
        int sx = self.getX(), sy = self.getY();

        // Maps each visited cell (encoded) to the first action taken from the start
        Map<Long, Action> firstAction = new HashMap<>();
        Queue<long[]> queue = new ArrayDeque<>();
        long startKey = encode(sx, sy);
        firstAction.put(startKey, Action.IDLE);
        queue.add(new long[]{sx, sy});

        // Shuffle once — all neighbours at the same BFS depth will use the same order
        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);

        while (!queue.isEmpty()) {
            long[] cur = queue.poll();
            int cx = (int) cur[0], cy = (int) cur[1];
            long curKey = encode(cx, cy);

            if (curKey != startKey && goal.test(curKey)) {
                return firstAction.get(curKey);
            }

            Action inherited = firstAction.get(curKey);
            for (Action dir : dirs) {
                int[] d = delta(dir);
                int nx = cx + d[0];
                int ny = cy + d[1];
                long key = encode(nx, ny);
                if (!firstAction.containsKey(key) && passable.test(nx, ny)) {
                    // If still on the start cell, record the direction taken;
                    // otherwise propagate the first action used to reach this branch
                    firstAction.put(key, cx == sx && cy == sy ? dir : inherited);
                    queue.add(new long[]{nx, ny});
                }
            }
        }
        return Action.IDLE;
    }

    /**
     * Full BFS from {@code self}'s position.
     * Returns all reachable cells mapped to the first action needed to reach them.
     * The start cell is included with the sentinel value {@link Action#IDLE}.
     * <p>
     * This flood-fill variant lets callers select the best reachable cell according
     * to any custom metric (e.g. the cell furthest from an enemy in {@link #moveAwayFrom}).
     * </p>
     *
     * @param self     the AI-controlled player (BFS origin)
     * @param passable predicate deciding whether a cell can be traversed
     * @return a map from encoded cell key to the first action needed to reach it
     */
    protected Map<Long, Action> bfsMap(Player self, Passable passable) {
        int sx = self.getX(), sy = self.getY();
        Map<Long, Action> firstAction = new HashMap<>();
        Queue<long[]> queue = new ArrayDeque<>();
        firstAction.put(encode(sx, sy), Action.IDLE);
        queue.add(new long[]{sx, sy});

        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);

        while (!queue.isEmpty()) {
            long[] cur = queue.poll();
            int cx = (int) cur[0], cy = (int) cur[1];
            Action inherited = firstAction.get(encode(cx, cy));
            for (Action dir : dirs) {
                int[] d = delta(dir);
                int nx = cx + d[0];
                int ny = cy + d[1];
                long key = encode(nx, ny);
                if (!firstAction.containsKey(key) && passable.test(nx, ny)) {
                    firstAction.put(key, cx == sx && cy == sy ? dir : inherited);
                    queue.add(new long[]{nx, ny});
                }
            }
        }
        return firstAction;
    }

    // -----------------------------------------------------------------------
    // Navigation
    // -----------------------------------------------------------------------

    /**
     * Returns the first action toward {@code (toX, toY)} via BFS.
     * Player collisions are respected for intermediate cells,
     * but ignored on the target cell so the AI can reach an enemy's tile.
     *
     * @param self  the AI-controlled player
     * @param toX   target X coordinate
     * @param toY   target Y coordinate
     * @param state the current game state
     * @return the first action toward the target, or {@link Action#IDLE} if already there or unreachable
     */
    protected Action bfsToward(Player self, int toX, int toY, GameState state) {
        if (self.getX() == toX && self.getY() == toY) return Action.IDLE;
        long targetKey = encode(toX, toY);
        return bfsFind(self,
                (x, y) -> (x == toX && y == toY) ? state.isPassable(x, y) : state.isPassable(x, y, self),
                key -> key == targetKey);
    }

    /**
     * Returns the first action toward the nearest safe cell (not threatened by any active bomb).
     * Uses BFS while respecting player collisions.
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return the first action toward safety, or {@link Action#IDLE} if no safe cell is reachable
     */
    protected Action fleeBombs(Player self, GameState state) {
        return bfsFind(self,
                (x, y) -> state.isPassable(x, y, self),
                key -> !isCellInDanger(decodeX(key), decodeY(key), state));
    }

    /**
     * Returns the first action toward the <em>furthest</em> reachable cell from {@code enemy},
     * computed via a full BFS flood-fill followed by a maximum search.
     * Outperforms the greedy 1-step approach in corridor mazes.
     * <p>
     * All reachable cells are evaluated; ties at the maximum distance are broken randomly
     * to avoid deterministic movement patterns.
     * </p>
     *
     * @param self   the AI-controlled player
     * @param enemy  the player to move away from
     * @param state  the current game state
     * @return the first action toward the furthest reachable cell from the enemy
     */
    protected Action moveAwayFrom(Player self, Player enemy, GameState state) {
        Map<Long, Action> map = bfsMap(self, (x, y) -> state.isPassable(x, y, self));
        List<Action> bestActions = new ArrayList<>();
        int bestDist = Integer.MIN_VALUE;
        for (Map.Entry<Long, Action> entry : map.entrySet()) {
            if (entry.getValue() == Action.IDLE) continue; // skip the start cell
            int cx = decodeX(entry.getKey());
            int cy = decodeY(entry.getKey());
            int dist = Math.abs(cx - enemy.getX()) + Math.abs(cy - enemy.getY());
            // Track all cells tied at the maximum distance for random tie-breaking
            if (dist > bestDist)       { bestDist = dist; bestActions.clear(); bestActions.add(entry.getValue()); }
            else if (dist == bestDist) { bestActions.add(entry.getValue()); }
        }
        return bestActions.isEmpty() ? Action.IDLE : bestActions.get(RNG.nextInt(bestActions.size()));
    }

    // -----------------------------------------------------------------------
    // Shared primitives
    // -----------------------------------------------------------------------

    /**
     * Returns whether the AI player's current cell is within the blast radius of any active bomb.
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return {@code true} if the player is in danger
     */
    protected boolean isInDanger(Player self, GameState state) {
        return isCellInDanger(self.getX(), self.getY(), state);
    }

    /**
     * Returns whether the cell {@code (x, y)} is within the blast radius of at least one active bomb.
     * Uses Manhattan distance as a conservative approximation.
     *
     * @param x     the X coordinate to test
     * @param y     the Y coordinate to test
     * @param state the current game state
     * @return {@code true} if the cell is threatened by an explosion
     */
    protected boolean isCellInDanger(int x, int y, GameState state) {
        for (GameState.BombInfo bomb : state.getActiveBombs()) {
            int dist = Math.abs(x - bomb.x()) + Math.abs(y - bomb.y());
            if (dist <= bomb.range()) return true;
        }
        return false;
    }

    /**
     * Returns the enemy closest to {@code self} by Manhattan distance.
     *
     * @param self    the reference player
     * @param enemies the list of enemy players
     * @return the nearest enemy, or {@code null} if the list is empty
     */
    protected Player nearest(Player self, List<Player> enemies) {
        return enemies.stream()
                .min(Comparator.comparingInt(e -> manhattan(self, e)))
                .orElse(null);
    }

    /**
     * Returns whether the AI can move in the given direction without hitting a wall or another player.
     *
     * @param self   the AI-controlled player
     * @param action a cardinal movement action
     * @param state  the current game state
     * @return {@code true} if the destination cell is passable
     */
    protected boolean canMove(Player self, Action action, GameState state) {
        int[] d = delta(action);
        return state.isPassable(self.getX() + d[0], self.getY() + d[1], self);
    }

    /**
     * Returns whether {@code enemy} is in direct line of sight of {@code self}:
     * same row or column, no wall between them, and distance within bomb range.
     * <p>
     * Checks horizontal alignment first, then vertical.
     * Walls between the two players are tested cell by cell (exclusive endpoints).
     * </p>
     *
     * @param self   the AI-controlled player
     * @param enemy  the target player
     * @param state  the current game state
     * @return {@code true} if the enemy is in a clear line of sight within bomb range
     */
    protected boolean hasLineOfSight(Player self, Player enemy, GameState state) {
        if (self.getY() == enemy.getY()) {
            int dist = Math.abs(self.getX() - enemy.getX());
            if (dist > self.getBombRange()) return false;
            int minX = Math.min(self.getX(), enemy.getX());
            int maxX = Math.max(self.getX(), enemy.getX());
            for (int x = minX + 1; x < maxX; x++) {
                if (!state.isPassable(x, self.getY())) return false;
            }
            return true;
        }
        if (self.getX() == enemy.getX()) {
            int dist = Math.abs(self.getY() - enemy.getY());
            if (dist > self.getBombRange()) return false;
            int minY = Math.min(self.getY(), enemy.getY());
            int maxY = Math.max(self.getY(), enemy.getY());
            for (int y = minY + 1; y < maxY; y++) {
                if (!state.isPassable(self.getX(), y)) return false;
            }
            return true;
        }
        return false;
    }

    /**
     * Returns whether there exists a reachable cell from {@code self} that lies outside
     * the blast radius of a bomb placed at the AI's current position.
     * Should be called before placing a bomb to avoid suicidal moves.
     * <p>
     * Uses BFS to find at least one reachable cell whose Manhattan distance from
     * the current position exceeds the bomb's blast range.
     * </p>
     *
     * @param self  the AI-controlled player
     * @param state the current game state
     * @return {@code true} if the AI can escape its own blast radius after placing a bomb
     */
    protected boolean canEscapeOwnBomb(Player self, GameState state) {
        int sx = self.getX(), sy = self.getY();
        int range = self.getBombRange();
        return bfsFind(self,
                (x, y) -> state.isPassable(x, y, self),
                key -> Math.abs(decodeX(key) - sx) + Math.abs(decodeY(key) - sy) > range
        ) != Action.IDLE;
    }

    // -----------------------------------------------------------------------
    // Basic utilities
    // -----------------------------------------------------------------------

    /**
     * Computes the Manhattan distance between two players.
     *
     * @param a the first player
     * @param b the second player
     * @return the sum of absolute differences in X and Y coordinates
     */
    protected int manhattan(Player a, Player b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
    }

    /**
     * Returns the {@code (dx, dy)} displacement vector for the given movement action.
     *
     * @param action a cardinal movement action
     * @return a two-element array {@code [dx, dy]}, or {@code [0, 0]} for non-movement actions
     */
    protected int[] delta(Action action) {
        return switch (action) {
            case MOVE_UP    -> new int[]{0, -1};
            case MOVE_DOWN  -> new int[]{0,  1};
            case MOVE_LEFT  -> new int[]{-1, 0};
            case MOVE_RIGHT -> new int[]{1,  0};
            default         -> new int[]{0,  0};
        };
    }

    /**
     * Encodes a cell coordinate pair {@code (x, y)} into a single {@code long} key.
     * X is stored in the upper 32 bits, Y in the lower 32 bits.
     * Allows O(1) HashMap lookups without allocating a Point object per cell.
     *
     * @param x the X coordinate
     * @param y the Y coordinate
     * @return the encoded key
     */
    protected static long encode(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    /**
     * Extracts the X coordinate from an encoded cell key.
     *
     * @param key a key produced by {@link #encode}
     * @return the X coordinate
     */
    private static int decodeX(long key) { return (int)(key >> 32); }

    /**
     * Extracts the Y coordinate from an encoded cell key.
     *
     * @param key a key produced by {@link #encode}
     * @return the Y coordinate
     */
    private static int decodeY(long key) { return (int) key; }
}