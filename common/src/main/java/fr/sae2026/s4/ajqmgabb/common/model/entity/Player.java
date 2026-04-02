package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Represents a player entity in the game, whether human or AI-controlled.
 * <p>
 * Manages health, position, bomb inventory, recharge scheduling, invincibility frames,
 * and active power-up effects. In online mode, authoritative state is pushed from the
 * server via {@link #syncFromServer} or the direct setters.
 * </p>
 */
public class Player {

    /** Default starting and maximum health points. */
    public static final int  DEFAULT_MAX_HP      = 3;

    /** Default maximum number of bombs the player can hold simultaneously. */
    public static final int  DEFAULT_MAX_BOMBS    = 3;

    /** Default blast radius of the player's bombs in cells. */
    public static final int  DEFAULT_BOMB_RANGE   = 2;

    /** Default bomb recharge delay in milliseconds after a bomb explodes. */
    public static final long DEFAULT_RECHARGE_MS  = 1000L;

    /** Duration of the invincibility window granted after taking a hit (1.5 s). */
    private static final long IFRAMES_MS = 1_500L;

    /** Unique identifier of this player. */
    private final int id;

    /** Current health points. */
    private int hp;

    /** Maximum health points. */
    private final int maxHp;

    /** Current X position on the map. */
    private int x;

    /** Current Y position on the map. */
    private int y;

    /** Maximum number of bombs the player can hold (non-final: can increase via kill reward). */
    private int maxBombs;

    /** Number of bombs currently available to place. */
    private int availableBombs;

    /** Blast radius of this player's bombs in cells. */
    private final int bombRange;

    /** Delay in milliseconds between a bomb exploding and the slot being recharged. */
    private final long bombRechargeMs;

    /** Queue of scheduled recharge timestamps (ms); each entry restores one bomb slot. */
    private final List<Long> rechargeQueue = new ArrayList<>();

    /** Timestamp (ms) until which the player is invincible (iframes or star power-up). */
    private long invincibleUntilMs = 0L;

    /** Timestamp (ms) until which the player benefits from a speed boost. */
    private long speedBoostUntilMs = 0L;

    /**
     * Constructs a player with default stats.
     *
     * @param id the unique player identifier
     * @param x  the starting X position
     * @param y  the starting Y position
     */
    public Player(int id, int x, int y) {
        this(id, x, y, DEFAULT_MAX_HP, DEFAULT_MAX_BOMBS, DEFAULT_BOMB_RANGE, DEFAULT_RECHARGE_MS);
    }

    /**
     * Constructs a player with fully customised stats.
     *
     * @param id             the unique player identifier
     * @param x              the starting X position
     * @param y              the starting Y position
     * @param maxHp          the maximum health points
     * @param maxBombs       the maximum number of simultaneous bombs
     * @param bombRange      the blast radius of the player's bombs
     * @param bombRechargeMs the recharge delay in milliseconds per bomb slot
     */
    public Player(int id, int x, int y, int maxHp, int maxBombs, int bombRange, long bombRechargeMs) {
        this.id = id; this.x = x; this.y = y;
        this.maxHp = maxHp; this.hp = maxHp;
        this.maxBombs = maxBombs; this.availableBombs = maxBombs;
        this.bombRange = bombRange; this.bombRechargeMs = bombRechargeMs;
    }

    /**
     * Called every game tick to process pending bomb recharges.
     * Any recharge whose scheduled time has elapsed restores one bomb slot,
     * up to the current maximum.
     *
     * @param nowMs the current game time in milliseconds
     */
    public void update(long nowMs) {
        Iterator<Long> it = rechargeQueue.iterator();
        while (it.hasNext()) {
            long rechargeAt = it.next();
            if (nowMs >= rechargeAt) {
                it.remove();
                if (availableBombs < maxBombs) availableBombs++;
            }
        }
    }

    /**
     * Attempts to move the player one cell in the given direction.
     * Movement is blocked by map boundaries, impassable cells, and active bombs.
     *
     * @param dir        the direction to move
     * @param maze       the current maze layout
     * @param activeBombs the list of bombs currently on the map
     * @return {@code true} if the move succeeded
     */
    public boolean move(Direction dir, Maze maze, List<Bomb> activeBombs) {
        int nx = x + dir.dx;
        int ny = y + dir.dy;
        if (!maze.inBounds(nx, ny)) return false;
        if (!maze.getCell(nx, ny).isPassable()) return false;
        for (Bomb bomb : activeBombs) {
            if (!bomb.hasExploded() && bomb.getX() == nx && bomb.getY() == ny) return false;
        }
        x = nx; y = ny;
        return true;
    }

    /**
     * Attempts to move the player one cell in the given direction,
     * also checking for player-to-player collisions.
     *
     * @param dir        the direction to move
     * @param maze       the current maze layout
     * @param activeBombs the list of bombs currently on the map
     * @param allPlayers  all players in the game (used for collision detection)
     * @return {@code true} if the move succeeded
     */
    public boolean move(Direction dir, Maze maze, List<Bomb> activeBombs, List<Player> allPlayers) {
        int nx = x + dir.dx;
        int ny = y + dir.dy;
        for (Player p : allPlayers) {
            if (p != this && p.isAlive() && p.getX() == nx && p.getY() == ny) return false;
        }
        return move(dir, maze, activeBombs);
    }

    /**
     * Places a bomb on the player's current cell if a bomb slot is available.
     *
     * @param nowMs the current game time in milliseconds
     * @return the newly created {@link Bomb}, or {@code null} if no bombs are available
     */
    public Bomb placeBomb(long nowMs) {
        if (availableBombs <= 0) return null;
        availableBombs--;
        return new Bomb(x, y, this, bombRange, nowMs);
    }

    /**
     * Schedules a bomb slot recharge to occur after {@link #bombRechargeMs} milliseconds.
     * Typically called by {@link Bomb} when it explodes.
     *
     * @param nowMs the current game time in milliseconds
     */
    public void scheduleBombRecharge(long nowMs) {
        rechargeQueue.add(nowMs + bombRechargeMs);
    }

    /**
     * Applies damage to the player. Has no effect if the player is currently invincible.
     * If the player survives, a 1.5-second invincibility window is automatically granted.
     * <p>
     * Uses {@code System.nanoTime() / 1_000_000} to stay consistent with the
     * JavaFX {@code AnimationTimer}, which also provides timestamps in milliseconds.
     * </p>
     *
     * @param amount the amount of damage to deal
     */
    public void takeDamage(int amount) {
        long nowMs = System.nanoTime() / 1_000_000;
        if (nowMs < invincibleUntilMs) return; // invincibility frames or star — ignore damage
        hp = Math.max(0, hp - amount);
        if (hp > 0) {
            invincibleUntilMs = nowMs + IFRAMES_MS;
        }
    }

    /**
     * Restores health points, capped at the player's maximum.
     *
     * @param amount the number of health points to restore
     */
    public void gainHp(int amount) {
        hp = Math.min(maxHp, hp + amount);
    }

    /**
     * Kill reward: grants the player one additional bomb slot.
     * Called by {@link Bomb} when an enemy is killed by this player's bomb.
     */
    public void addBombSlot() {
        maxBombs++;
        availableBombs++;
    }

    /**
     * Activates a speed boost power-up until the specified timestamp.
     * If a boost is already active, extends it only if {@code untilMs} is later.
     *
     * @param untilMs the expiry timestamp in milliseconds
     */
    public void activateSpeedBoost(long untilMs) {
        speedBoostUntilMs = Math.max(speedBoostUntilMs, untilMs);
    }

    /**
     * Activates star invincibility until the specified timestamp.
     * If invincibility is already active, extends it only if {@code untilMs} is later.
     *
     * @param untilMs the expiry timestamp in milliseconds
     */
    public void activateStar(long untilMs) {
        invincibleUntilMs = Math.max(invincibleUntilMs, untilMs);
    }

    /**
     * Returns whether the player is currently invincible (iframes or star power-up).
     *
     * @return {@code true} if the player cannot take damage right now
     */
    public boolean isInvincible() {
        return System.nanoTime() / 1_000_000 < invincibleUntilMs;
    }

    /**
     * Returns whether the player currently has an active speed boost.
     *
     * @return {@code true} if the speed boost power-up is active
     */
    public boolean isSpeedBoosted() {
        return System.nanoTime() / 1_000_000 < speedBoostUntilMs;
    }

    /**
     * @return {@code true} if the player has at least 1 health point remaining
     */
    public boolean isAlive() { return hp > 0; }

    /**
     * Synchronises position and health from a server-side snapshot.
     * Used on the client in online mode to apply the authoritative server state.
     *
     * @param newX  the server-authoritative X position
     * @param newY  the server-authoritative Y position
     * @param newHp the server-authoritative health points
     */
    public void syncFromServer(int newX, int newY, int newHp) {
        this.x  = newX;
        this.y  = newY;
        this.hp = Math.max(0, newHp);
    }

    /**
     * Directly sets the player's position (online mode — server authoritative).
     *
     * @param x the new X coordinate
     * @param y the new Y coordinate
     */
    public void setPosition(int x, int y) { this.x = x; this.y = y; }

    /**
     * Directly sets the player's health points (online mode — server authoritative).
     *
     * @param hp the new health value (clamped to 0 minimum)
     */
    public void setHp(int hp) { this.hp = Math.max(0, hp); }

    /**
     * Directly sets the number of available bombs (online mode — server authoritative).
     *
     * @param n the new available bomb count (clamped to 0 minimum)
     */
    public void setAvailableBombs(int n) { this.availableBombs = Math.max(0, n); }

    /** @return the unique identifier of this player */
    public int  getId()             { return id; }

    /** @return the current health points */
    public int  getHp()             { return hp; }

    /** @return the maximum health points */
    public int  getMaxHp()          { return maxHp; }

    /** @return the current X position on the map */
    public int  getX()              { return x; }

    /** @return the current Y position on the map */
    public int  getY()              { return y; }

    /** @return the maximum number of bombs the player can hold */
    public int  getMaxBombs()       { return maxBombs; }

    /** @return the number of bomb slots currently available */
    public int  getAvailableBombs() { return availableBombs; }

    /** @return the blast radius of this player's bombs in cells */
    public int  getBombRange()      { return bombRange; }


}