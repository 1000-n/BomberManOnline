package fr.sae2026.s4.ajqmgabb.client.render;

import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.sprite.ThemePack;
import fr.sae2026.s4.ajqmgabb.client.sprite.ThemeRegistry;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Explosion;
import fr.sae2026.s4.ajqmgabb.common.model.entity.NuclearBomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.entity.PowerUp;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.List;

/**
 * The core 2D graphics engine for the game.
 * <p>
 * This class strictly separates rendering from game logic. It reads the states of all entities
 * and draws them onto a JavaFX {@link GraphicsContext}.
 * <p>
 * <b>Pedagogical Note - The Painter's Algorithm:</b>
 * To create the illusion of depth in a 2D game, elements must be drawn in a very specific order,
 * from the background to the foreground. If you draw the player first, and then the floor,
 * the floor will cover the player!
 * <br>This renderer follows this strict drawing order:
 * <ol>
 * <li>Floor (Background)</li>
 * <li>Walls (Obstacles)</li>
 * <li>Power-ups</li>
 * <li>Nuclear Bomb (Base item on the floor)</li>
 * <li>Animated Explosions</li>
 * <li>Animated Bombs</li>
 * <li>Players (Foreground Entities)</li>
 * <li>Red Flash Effect (Screen overlay for damage)</li>
 * <li>HUD (Hearts, Bombs UI, always on top)</li>
 * <li>Nuclear Countdown Timer</li>
 * </ol>
 *
 */
public class GameRenderer {

    private static final int HUD_HEIGHT = 54;
    private static final int ICON       = 32;
    private static final int ICON_GAP   =  4;

    /** Duration of the red screen flash effect when the local player takes damage. */
    private static final long DAMAGE_FLASH_MS = 300L;

    /** The visual theme snapshot acquired at the start of the game session. */
    private final ThemePack theme;
    private final int mazeW;
    private final int mazeH;

    /** The dynamic dimension (width and height) of a single square grid tile in pixels. */
    private final int tileSize;

    private boolean won           = false;
    private int     localPlayerId = -1;

    /** Timestamp tracking how long the red damage overlay should remain on screen. */
    private long damageFlashUntilMs = -1L;

    /** 2D array caching the specific floor sprite variation for each cell to prevent visual repetition. */
    private final int[][] groundVariant;

    /** 2D array caching the specific wall sprite variation for each cell. */
    private final int[][] wallVariant;

    /**
     * Initializes the rendering engine and pre-calculates the deterministic background patterns.
     *
     * @param maze     The logical maze containing the grid dimensions.
     * @param tileSize The pre-calculated size in pixels for rendering a single grid cell.
     */
    public GameRenderer(Maze maze, int tileSize) {
        // Snapshots the theme. Changing themes mid-game will not affect this instance.
        this.theme    = ThemeRegistry.getInstance().current();

        this.mazeW    = maze.getWidth();
        this.mazeH    = maze.getHeight();
        this.tileSize = tileSize;

        this.groundVariant = new int[mazeW][mazeH];
        this.wallVariant   = new int[mazeW][mazeH];

        // Generate pseudo-random, yet deterministic, terrain patterns.
        // Using primes (7, 13, 11, 5) creates a varied, non-repeating look without needing Math.random().
        for (int x = 0; x < mazeW; x++) {
            for (int y = 0; y < mazeH; y++) {
                groundVariant[x][y] = ((x * 7 + y * 13) % 6) + 1;
                wallVariant[x][y]   = ((x * 11 + y * 5) % 8) + 1;
            }
        }
    }

    public int canvasWidth()  { return mazeW * tileSize; }
    public int canvasHeight() { return mazeH * tileSize + HUD_HEIGHT; }
    public int getTile()      { return tileSize; }

    /**
     * Triggers the red screen overlay effect, indicating the player just took damage.
     * @param nowMs The exact timestamp when the damage occurred.
     */
    public void triggerDamageFlash(long nowMs) {
        damageFlashUntilMs = nowMs + DAMAGE_FLASH_MS;
    }

    /**
     * The master method called every frame by the GameLoop to draw the entire scene.
     *
     * @param gc          The JavaFX GraphicsContext to draw onto.
     * @param maze        The structural map.
     * @param players     The list of players (both views and logical entities).
     * @param bombs       The list of active bombs.
     * @param explosions  The list of active explosions.
     * @param powerUps    The list of items on the floor.
     * @param nuclearBomb The nuclear bomb entity, if present.
     * @param nowMs       The current system timestamp for animation synchronization.
     */
    public void render(GraphicsContext gc, Maze maze,
                       List<? extends Player>    players,
                       List<? extends Bomb>       bombs,
                       List<? extends Explosion>  explosions,
                       List<PowerUp>              powerUps,
                       NuclearBomb                nuclearBomb,
                       long nowMs) {

        // Step 0: Clear the canvas with a black background
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, canvasWidth(), canvasHeight());

        // Step 1 & 2: Draw the terrain
        drawMaze(gc, maze);

        // Step 3 & 4: Draw items on the floor
        drawPowerUps(gc, powerUps);
        drawNuclearBombIdle(gc, nuclearBomb, nowMs);

        // Step 5 & 6: Draw the dangerous physics entities
        drawExplosions(gc, explosions, nowMs);
        drawBombs(gc, bombs, nowMs);

        // Step 7: Draw the characters over everything else
        drawPlayers(gc, players, nowMs);

        // Step 8: Apply the full-screen damage overlay if active
        if (nowMs < damageFlashUntilMs) {
            // Calculate a fading alpha value so the red flashes sharply then slowly fades out
            double alpha = 0.35 * (damageFlashUntilMs - nowMs) / (double) DAMAGE_FLASH_MS;
            gc.setFill(Color.rgb(220, 0, 0, Math.min(alpha, 0.35)));
            gc.fillRect(0, 0, canvasWidth(), mazeH * tileSize);
        }

        // Step 9 & 10: Draw the non-diegetic UI elements (HUD)
        drawOverlay(gc, players);
        drawNuclearCountdown(gc, nuclearBomb, nowMs);

        if (won) drawWinOverlay(gc);
    }

    /** * Overloaded backward-compatibility method.
     * Allows older code that doesn't support power-ups or nukes to still call the renderer.
     */
    public void render(GraphicsContext gc, Maze maze,
                       List<? extends Player>   players,
                       List<? extends Bomb>      bombs,
                       List<? extends Explosion> explosions,
                       long nowMs) {
        render(gc, maze, players, bombs, explosions, List.of(), null, nowMs);
    }

    private void drawMaze(GraphicsContext gc, Maze maze) {
        for (int x = 0; x < mazeW; x++) {
            for (int y = 0; y < mazeH; y++) {
                CellType type = maze.getCell(x, y).getType();
                int px = x * tileSize, py = y * tileSize;
                boolean isBorder = x == 0 || x == mazeW - 1 || y == 0 || y == mazeH - 1;

                // Draw ground under everything to prevent black voids when a wall is destroyed
                switch (type) {
                    case FLOOR, SPAWN -> {
                        drawSprite(gc, theme.ground(groundVariant[x][y]), px, py);
                    }
                    case WALL -> {
                        drawSprite(gc, theme.ground(groundVariant[x][y]), px, py);
                        drawSprite(gc, theme.wallSolid(isBorder), px, py);
                    }
                    case DESTRUCTIBLE_WALL -> {
                        drawSprite(gc, theme.ground(groundVariant[x][y]), px, py);
                        drawSprite(gc, theme.wallBreakable(), px, py);
                    }
                }
            }
        }
    }

    private void drawPowerUps(GraphicsContext gc, List<PowerUp> powerUps) {
        if (powerUps == null) return;
        double r  = tileSize * 0.38;
        double cx = tileSize * 0.5;

        for (PowerUp pu : powerUps) {
            if (pu.isCollected()) continue;

            double px = pu.getX() * tileSize;
            double py = pu.getY() * tileSize;

            // Draw colored circles with unicode symbols for power-ups
            switch (pu.getType()) {
                case SPEED_BOOST -> {
                    gc.setFill(Color.GOLD);
                    gc.fillOval(px + cx - r, py + cx - r, r * 2, r * 2);
                    gc.setFill(Color.BLACK);
                    gc.setFont(Font.font("Arial", FontWeight.BOLD, tileSize * 0.45));
                    gc.setTextAlign(TextAlignment.CENTER);
                    gc.fillText("⚡", px + cx, py + cx + tileSize * 0.15);
                }
                case EXTRA_HEART -> {
                    gc.setFill(Color.HOTPINK);
                    gc.fillOval(px + cx - r, py + cx - r, r * 2, r * 2);
                    gc.setFill(Color.WHITE);
                    gc.setFont(Font.font("Arial", FontWeight.BOLD, tileSize * 0.45));
                    gc.setTextAlign(TextAlignment.CENTER);
                    gc.fillText("♥", px + cx, py + cx + tileSize * 0.15);
                }
                case STAR -> {
                    gc.setFill(Color.DEEPSKYBLUE);
                    gc.fillOval(px + cx - r, py + cx - r, r * 2, r * 2);
                    gc.setFill(Color.WHITE);
                    gc.setFont(Font.font("Arial", FontWeight.BOLD, tileSize * 0.45));
                    gc.setTextAlign(TextAlignment.CENTER);
                    gc.fillText("★", px + cx, py + cx + tileSize * 0.15);
                }
            }
        }
    }

    private void drawNuclearBombIdle(GraphicsContext gc, NuclearBomb nuke, long nowMs) {
        if (nuke == null || nuke.hasExploded()) return;

        double px = nuke.getX() * tileSize;
        double py = nuke.getY() * tileSize;
        double cx = tileSize * 0.5;
        double r  = tileSize * 0.4;

        Color col = Color.DARKORANGE;

        // If activated, blink the bomb red faster and faster as time runs out
        if (nuke.isActivated()) {
            long rem = nuke.getCountdownRemainingMs(nowMs);
            boolean redFrame = (nowMs / Math.max(50, rem / 10)) % 2 == 0;
            col = redFrame ? Color.RED : Color.ORANGERED;
        }

        gc.setFill(col);
        gc.fillOval(px + cx - r, py + cx - r, r * 2, r * 2);
        gc.setFill(Color.BLACK);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, tileSize * 0.45));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("☢", px + cx, py + cx + tileSize * 0.15);
    }

    private void drawNuclearCountdown(GraphicsContext gc, NuclearBomb nuke, long nowMs) {
        if (nuke == null || !nuke.isActivated() || nuke.hasExploded()) return;

        long remainMs = nuke.getCountdownRemainingMs(nowMs);
        double seconds = remainMs / 1000.0;

        // If less than 2 seconds remain, strobe the UI bar aggressively
        boolean urgent = remainMs < 2_000L && (nowMs / 200) % 2 == 0;
        Color bgColor = urgent ? Color.rgb(200, 0, 0, 0.85) : Color.rgb(30, 30, 30, 0.80);

        int barW = 260, barH = 34;
        int bx = (canvasWidth() - barW) / 2;
        int by = 6;

        gc.setFill(bgColor);
        gc.fillRoundRect(bx, by, barW, barH, 10, 10);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 15));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(String.format("☢ DANGER — %.1f s ☢", seconds), canvasWidth() / 2.0, by + 22);
    }

    private void drawExplosions(GraphicsContext gc, List<? extends Explosion> explosions, long nowMs) {
        for (Explosion exp : explosions) {
            int frame   = 0;
            int variant = 0;

            // Extract visual metadata if the explosion is decorated as a View
            if (exp instanceof ExplosionView ev) {
                frame   = ev.getCurrentFrame(nowMs);
                variant = ev.getVariant();
            }

            Image img = theme.explosion(variant, frame);

            // Draw the exact same explosion sprite on every affected cell
            for (int[] cell : exp.getAffectedCells()) {
                drawSprite(gc, img, cell[0] * tileSize, cell[1] * tileSize);
            }
        }
    }

    private void drawBombs(GraphicsContext gc, List<? extends Bomb> bombs, long nowMs) {
        for (Bomb b : bombs) {
            if (b.hasExploded()) continue;
            int frame = 0;

            // Extract animation frame if the bomb is decorated as a View
            if (b instanceof BombView bv) frame = bv.getCurrentFrame(nowMs);
            drawSprite(gc, theme.bomb(frame), b.getX() * tileSize, b.getY() * tileSize);
        }
    }

    private void drawPlayers(GraphicsContext gc, List<? extends Player> players, long nowMs) {
        for (Player p : players) {
            // If the player object is wrapped in a PlayerView, we can render smooth sliding animations
            if (p instanceof PlayerView pv) {
                double vx = pv.getVisualX(tileSize);
                double vy = pv.getVisualY(tileSize);

                // Death rendering
                if (!p.isAlive()) {
                    Image death = theme.characterDeath(pv.getCharId(), pv.getDeathFrame(nowMs));
                    if (death != null) drawSprite(gc, death, vx, vy);
                    else              drawDeathCross(gc, vx, vy);
                    continue;
                }

                // Handle invincibility blinking
                if (!pv.isVisibleThisFrame(nowMs)) continue;

                // Draw a golden aura if the player is invincible (but don't draw it on the frame they took damage)
                if (p.isInvincible() && !pv.wasDamagedThisTick()) {
                    gc.setFill(Color.rgb(255, 215, 0, 0.30));
                    gc.fillOval(vx - 2, vy - 2, tileSize + 4, tileSize + 4);
                }

                // Select the correct walking or idle sprite based on movement status
                Image img = pv.isWalking()
                        ? theme.characterWalking(pv.getCharId(), pv.getLastDir(), pv.getSpriteFrame())
                        : theme.characterWalking(pv.getCharId(), pv.getLastDir(), 0);
                if (img != null) drawSprite(gc, img, vx, vy);

                // Draw a glowing blue ring around the player if they have the Speed Boost power-up
                if (p.isSpeedBoosted()) {
                    gc.setStroke(Color.rgb(0, 200, 255, 0.60));
                    gc.setLineWidth(2);
                    gc.strokeOval(vx + 1, vy + 1, tileSize - 2, tileSize - 2);
                }
            } else {
                // Fallback for purely logical Player objects (no smooth sliding, snaps to grid)
                if (!p.isAlive()) {
                    drawDeathCross(gc, p.getX() * tileSize, p.getY() * tileSize);
                    continue;
                }
                Image img = theme.characterIdle(0);
                if (img != null) drawSprite(gc, img, p.getX() * tileSize, p.getY() * tileSize);
            }
        }
    }

    /** Helper method to draw a simple red 'X' when a player dies and no death sprite is available. */
    private void drawDeathCross(GraphicsContext gc, double px, double py) {
        gc.setStroke(Color.RED);
        gc.setLineWidth(3);
        double margin = Math.max(2, tileSize * 0.15);
        gc.strokeLine(px + margin, py + margin, px + tileSize - margin, py + tileSize - margin);
        gc.strokeLine(px + tileSize - margin, py + margin, px + margin, py + tileSize - margin);
    }

    public void setWon(boolean won)            { this.won = won; }

    /** Sets the ID used to identify which player's health/bombs to show on the HUD. */
    public void setLocalPlayerId(int playerId) { this.localPlayerId = playerId; }

    /** Draws a semi-transparent dark overlay and a "Victory" graphic at the end of the game. */
    private void drawWinOverlay(GraphicsContext gc) {
        gc.setFill(Color.rgb(0, 0, 0, 0.35));
        gc.fillRect(0, 0, canvasWidth(), canvasHeight());
        Image img = theme.winImage();
        if (img == null) return;

        // Center the victory image
        double x = (canvasWidth()  - img.getWidth())  / 2.0;
        double y = (canvasHeight() - img.getHeight()) / 2.0;
        gc.drawImage(img, x, y);
    }

    /** Draws the top HUD containing the local player's health, bombs, and active buffs. */
    private void drawOverlay(GraphicsContext gc, List<? extends Player> players) {
        if (players.isEmpty()) return;

        Player p = null;
        if (localPlayerId >= 0) {
            for (Player pl : players) {
                if (pl.getId() == localPlayerId) { p = pl; break; }
            }
        }
        if (p == null) p = players.get(0); // Fallback to the first player if ID not found

        int pad = 6;
        int top = 8;

        // Draw Health Hearts
        int heartsW = p.getMaxHp() * (ICON + ICON_GAP) - ICON_GAP;
        gc.setFill(Color.rgb(0, 0, 0, 0.55));
        gc.fillRoundRect(top - pad, top - pad, heartsW + pad * 2, ICON + pad * 2, 10, 10);
        int x = top;
        for (int i = 0; i < p.getMaxHp(); i++) {
            Image heart = i < p.getHp() ? theme.heartFull() : theme.heartEmpty();
            gc.drawImage(heart, x, top, ICON, ICON);
            x += ICON + ICON_GAP;
        }

        // Draw Available Bombs
        int available = p.getAvailableBombs();
        if (available > 0) {
            int bombsW = available * (ICON + ICON_GAP) - ICON_GAP;
            int bx     = canvasWidth() - top - bombsW; // Align to the right edge
            gc.setFill(Color.rgb(0, 0, 0, 0.55));
            gc.fillRoundRect(bx - pad, top - pad, bombsW + pad * 2, ICON + pad * 2, 10, 10);
            for (int i = 0; i < available; i++) {
                gc.drawImage(theme.bomb(0), bx, top, ICON, ICON);
                bx += ICON + ICON_GAP;
            }
        }

        drawActiveBuffs(gc, p, top);
    }

    /** Draws the status icons (Speed, Star) in the top center of the screen if they are active. */
    private void drawActiveBuffs(GraphicsContext gc, Player p, int top) {
        double cy = top + ICON * 0.75;
        double bx = canvasWidth() / 2.0 - ICON;
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        gc.setTextAlign(TextAlignment.CENTER);

        if (p.isSpeedBoosted()) {
            gc.setFill(Color.GOLD);
            gc.fillText("⚡", bx, cy);
            bx += ICON + 4;
        }
        if (p.isInvincible()) {
            gc.setFill(Color.DEEPSKYBLUE);
            gc.fillText("★", bx, cy);
        }
    }

    /**
     * Helper method to draw a scaling-aware sprite image to the canvas.
     *
     * @param gc  The GraphicsContext to draw onto.
     * @param img The JavaFX Image object.
     * @param px  The exact pixel X coordinate.
     * @param py  The exact pixel Y coordinate.
     */
    private void drawSprite(GraphicsContext gc, Image img, double px, double py) {
        if (img == null) return;
        gc.drawImage(img, px, py, tileSize, tileSize);
    }
}