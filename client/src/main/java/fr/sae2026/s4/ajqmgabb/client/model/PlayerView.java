package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.List;

/**
 * Client-side decorator (implemented via inheritance) for the {@link Player} entity.
 * <p>
 * This class isolates the graphical and animation states from the core physical rules inherited
 * from the {@code Player} class. It is responsible for making movement appear smooth on the client,
 * even when the underlying server data (or offline grid logic) moves in discrete, blocky steps.
 * <ul>
 * <li><b>Walking Animation:</b> The {@code isWalking} flag remains true as long as the visual X/Y
 * coordinates have not caught up to the logical target X/Y coordinates. The sprite frame cycles
 * every 40 ms, completing exactly one 3-frame animation cycle per grid tile crossed.</li>
 * <li><b>Threshold Interpolation:</b> To prevent "rubber-banding", if the visual position falls too
 * far behind the server's target position (distance > THRESHOLD_GRID), the view instantly teleports
 * to catch up. Otherwise, it smoothly slides towards the target.</li>
 * <li><b>Death Animation:</b> Locks a timestamp the moment the player dies to play a sequential
 * dying animation without blocking the main game loop.</li>
 * </ul>
 */
public class PlayerView extends Player {

    /** Maximum allowed distance (in grid cells) between visual and target positions before forcing a teleport. */
    private static final double THRESHOLD_GRID = 1.5;

    /** Base sliding speed. At this rate, crossing one grid tile takes 120 ms. */
    private static final double SLIDE_SPEED_GRID_MS = 1.0 / 120.0;

    /** Duration of a single walking frame. 3 frames at 40ms = 120ms (exactly one tile slide duration). */
    private static final long   FRAME_DURATION_MS = 40L;

    /** Duration of a single death animation frame. */
    private static final long   DEATH_FRAME_MS    = 150L;

    /** Total number of frames in the death sequence. */
    private static final int    DEATH_FRAMES      = 2;

    private final int charId;
    private Direction lastDir     = Direction.DOWN;
    private int       spriteFrame = 0;
    private boolean   isWalking   = false;
    private long      lastFrameMs = 0;

    // Visual tracking coordinates (floating point for smooth sub-pixel sliding)
    private double  visualX;
    private double  visualY;
    private double  targetX;
    private double  targetY;

    private long    lastUpdateMs = -1L;
    private long    deathStartMs = -1L;

    /** Health Points recorded during the previous tick, used to detect damage taken in the current tick. */
    private int  prevHp = -1;

    /** Flag indicating if the player took damage between the last tick and the current tick. */
    private boolean damagedThisTick = false;

    /**
     * Constructs the visual representation of a player.
     *
     * @param id     The network ID or local ID of the player.
     * @param x      Initial X grid coordinate.
     * @param y      Initial Y grid coordinate.
     * @param charId The visual character model identifier.
     */
    public PlayerView(int id, int x, int y, int charId) {
        super(id, x, y);
        this.charId  = charId;
        this.visualX = x;
        this.visualY = y;
        this.targetX = x;
        this.targetY = y;
    }

    /**
     * Authoritative position update (usually called when receiving data from the server).
     * This method calculates the trajectory vector to infer which direction the sprite
     * should face, and applies the threshold logic to determine if the sprite should
     * slide to the new location or teleport instantly.
     *
     * @param gx The new authoritative X grid coordinate.
     * @param gy The new authoritative Y grid coordinate.
     */
    @Override
    public void setPosition(int gx, int gy) {
        super.setPosition(gx, gy);
        double dx     = gx - visualX;
        double dy     = gy - visualY;
        double distSq = dx * dx + dy * dy;
        if (distSq > THRESHOLD_GRID * THRESHOLD_GRID) {
            visualX = gx;
            visualY = gy;
        } else if (distSq > 0.0001) {
            if (Math.abs(dx) >= Math.abs(dy)) {
                lastDir = dx > 0 ? Direction.RIGHT : Direction.LEFT;
            } else {
                lastDir = dy > 0 ? Direction.DOWN : Direction.UP;
            }
        }

        targetX = gx;
        targetY = gy;
    }

    /**
     * Attempts to move the player locally.
     * If the physics engine (inherited from {@code Player}) allows the move,
     * this method updates the facing direction and sets the new visual slide target.
     */
    @Override
    public boolean move(Direction dir, Maze maze, List<Bomb> activeBombs) {
        boolean moved = super.move(dir, maze, activeBombs);
        if (moved) {
            lastDir = dir;
            targetX = getX();
            targetY = getY();
        }
        return moved;
    }

    /**
     * Drops a bomb at the player's current logical location.
     * <p>
     * <b>Pedagogical Note - Covariant Return Type:</b> We override the parent method
     * to return a {@link BombView} instead of a raw {@code Bomb}. Since {@code BombView}
     * extends {@code Bomb}, this fulfills the parent contract while providing the client
     * renderer with the visual metadata it needs (like the explosion color variant) without casting.
     */
    @Override
    public BombView placeBomb(long nowMs) {
        Bomb b = super.placeBomb(nowMs);
        if (b == null) return null;
        return new BombView(getX(), getY(), this, getBombRange(), nowMs, charId % 8);
    }

    /**
     * Ticks the player's logic and updates their visual sliding interpolation.
     *
     * @param nowMs The current system timestamp in milliseconds.
     */
    @Override
    public void update(long nowMs) {
        if (prevHp < 0) prevHp = getHp();
        damagedThisTick = getHp() < prevHp;
        prevHp = getHp();

        super.update(nowMs);

        if (lastUpdateMs >= 0) {
            long deltaMs = nowMs - lastUpdateMs;
            if (deltaMs > 0) {
                double dx     = targetX - visualX;
                double dy     = targetY - visualY;
                double distSq = dx * dx + dy * dy;
                if (distSq > 0.00001) {
                    double dist = Math.sqrt(distSq);
                    double step = SLIDE_SPEED_GRID_MS * deltaMs;
                    if (step >= dist) {
                        visualX = targetX;
                        visualY = targetY;
                    } else {
                        visualX += dx / dist * step;
                        visualY += dy / dist * step;
                    }
                }
            }
        }
        lastUpdateMs = nowMs;

        double dvx = targetX - visualX;
        double dvy = targetY - visualY;
        isWalking = dvx * dvx + dvy * dvy > 0.0001;
        if (isWalking && nowMs - lastFrameMs >= FRAME_DURATION_MS) {
            spriteFrame = (spriteFrame + 1) % 3;
            lastFrameMs = nowMs;
        }

        if (!isAlive() && deathStartMs < 0) deathStartMs = nowMs;
    }

    /** * Authoritative synchronization from the server (used in Online mode).
     * Synchronizes both position and health instantly.
     */
    public void syncFromServer(int x, int y, int hp) {
        setPosition(x, y);
        setHp(hp);
    }

    public int       getCharId()     { return charId; }
    public Direction getLastDir()    { return lastDir; }
    public int       getSpriteFrame() { return spriteFrame; }
    public boolean   isWalking()      { return isWalking; }

    /** @return The absolute pixel X coordinate for the renderer. */
    public double    getVisualX(int tileSize) { return visualX * tileSize; }

    /** @return The absolute pixel Y coordinate for the renderer. */
    public double    getVisualY(int tileSize) { return visualY * tileSize; }

    /**
     * Calculates the current frame of the death animation based on time since death.
     * It locks on the final frame (a tombstone or skeleton) once the sequence finishes.
     */
    public int getDeathFrame(long nowMs) {
        if (deathStartMs < 0) return 0;
        return (int) Math.min(DEATH_FRAMES - 1, (nowMs - deathStartMs) / DEATH_FRAME_MS);
    }

    /** @return {@code true} if the player's health decreased during the current update cycle. */
    public boolean wasDamagedThisTick() { return damagedThisTick; }

    /**
     * Determines if the player sprite should be drawn to the screen this frame.
     * When the player is invincible (e.g., after taking damage or picking up a star),
     * this creates a blinking effect by toggling visibility every 100 milliseconds.
     */
    public boolean isVisibleThisFrame(long nowMs) {
        if (!isInvincible()) return true;
        return (nowMs / 100) % 2 == 0;
    }
}