package fr.sae2026.s4.ajqmgabb.client.render;

import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.sprite.SpriteLoader;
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
 * Sépare tout le rendu de la logique de jeu dans App.
 *
 * Ordre de dessin (painter's algorithm — du fond vers le dessus) :
 *  1. Sol (ground variant aléatoire par cellule, stable via seed x+y)
 *  2. Murs (block variant stable)
 *  3. Power-ups
 *  4. Bombe nucléaire
 *  5. Explosions animées
 *  6. Bombes animées (mèche)
 *  7. Joueurs (sprites directionnels ou idle) avec clignotement si invincibles
 *  8. Flash rouge (dégât reçu par le joueur local)
 *  9. HUD (cœurs, bombes)
 * 10. Compte à rebours nucléaire si actif
 */
public class GameRenderer {

    private static final int HUD_HEIGHT = 54;
    private static final int ICON     = 32; // taille des icônes HUD
    private static final int ICON_GAP =  4; // espace entre icônes

    /** Durée du flash rouge à l'écran après un dégât (ms). */
    private static final long DAMAGE_FLASH_MS = 300L;

    private final SpriteLoader sprites;
    private final int mazeW;
    private final int mazeH;
    private final int tileSize;
    private boolean won           = false;
    private int     localPlayerId = -1;

    /** Timestamp de fin du flash rouge (-1 = pas actif). */
    private long damageFlashUntilMs = -1L;

    /** Variants stables par case — calculés une seule fois à la construction. */
    private final int[][] groundVariant;
    private final int[][] wallVariant;

    public GameRenderer(Maze maze, int tileSize) {
        this.sprites = new SpriteLoader();
        this.mazeW   = maze.getWidth();
        this.mazeH   = maze.getHeight();
        this.tileSize = tileSize;
        this.groundVariant = new int[mazeW][mazeH];
        this.wallVariant   = new int[mazeW][mazeH];
        for (int x = 0; x < mazeW; x++) {
            for (int y = 0; y < mazeH; y++) {
                groundVariant[x][y] = ((x * 7 + y * 13) % 6) + 1; // 1-6
                wallVariant[x][y]   = ((x * 11 + y * 5) % 8) + 1; // 1-8
            }
        }
    }

    public int canvasWidth()  { return mazeW * tileSize; }
    public int canvasHeight() { return mazeH * tileSize + HUD_HEIGHT; }
    public int getTile()      { return tileSize; }

    /** Déclenche le flash rouge (dégât reçu). */
    public void triggerDamageFlash(long nowMs) {
        damageFlashUntilMs = nowMs + DAMAGE_FLASH_MS;
    }

    // -----------------------------------------------------------------------
    // Entrée principale appelée depuis AnimationTimer
    // -----------------------------------------------------------------------

    public void render(GraphicsContext gc, Maze maze,
                       List<? extends Player>    players,
                       List<? extends Bomb>       bombs,
                       List<? extends Explosion>  explosions,
                       List<PowerUp>              powerUps,
                       NuclearBomb                nuclearBomb,
                       long nowMs) {

        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, canvasWidth(), canvasHeight());

        drawMaze(gc, maze);
        drawPowerUps(gc, powerUps);
        drawNuclearBombIdle(gc, nuclearBomb, nowMs);
        drawExplosions(gc, explosions, nowMs);
        drawBombs(gc, bombs, nowMs);
        drawPlayers(gc, players, nowMs);

        // Flash rouge par-dessus tout le jeu
        if (nowMs < damageFlashUntilMs) {
            double alpha = 0.35 * (damageFlashUntilMs - nowMs) / (double) DAMAGE_FLASH_MS;
            gc.setFill(Color.rgb(220, 0, 0, Math.min(alpha, 0.35)));
            gc.fillRect(0, 0, canvasWidth(), mazeH * tileSize);
        }

        drawOverlay(gc, players);
        drawNuclearCountdown(gc, nuclearBomb, nowMs);
        if (won) drawWinOverlay(gc);
    }

    /** Surcharge sans power-ups ni bombe nucléaire (rétrocompatibilité). */
    public void render(GraphicsContext gc, Maze maze,
                       List<? extends Player>   players,
                       List<? extends Bomb>      bombs,
                       List<? extends Explosion> explosions,
                       long nowMs) {
        render(gc, maze, players, bombs, explosions, List.of(), null, nowMs);
    }

    // -----------------------------------------------------------------------
    // Sol et murs
    // -----------------------------------------------------------------------

    private void drawMaze(GraphicsContext gc, Maze maze) {
        for (int x = 0; x < mazeW; x++) {
            for (int y = 0; y < mazeH; y++) {
                CellType type = maze.getCell(x, y).getType();
                int px = x * tileSize, py = y * tileSize;
                switch (type) {
                    case FLOOR, SPAWN -> {
                        drawSprite(gc, sprites.getGround(groundVariant[x][y]), px, py);
                    }
                    case WALL -> {
                        drawSprite(gc, sprites.getGround(groundVariant[x][y]), px, py);
                        boolean isBorder = x == 0 || x == mazeW - 1 || y == 0 || y == mazeH - 1;
                        drawSprite(gc, sprites.getWall(isBorder ? 4 : 8), px, py);
                    }
                    case DESTRUCTIBLE_WALL -> {
                        drawSprite(gc, sprites.getGround(groundVariant[x][y]), px, py);
                        drawSprite(gc, sprites.getWall(3), px, py);
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Power-ups
    // -----------------------------------------------------------------------

    private void drawPowerUps(GraphicsContext gc, List<PowerUp> powerUps) {
        if (powerUps == null) return;
        double r  = tileSize * 0.38;
        double cx = tileSize * 0.5;
        for (PowerUp pu : powerUps) {
            if (pu.isCollected()) continue;
            double px = pu.getX() * tileSize;
            double py = pu.getY() * tileSize;
            switch (pu.getType()) {
                case SPEED_BOOST -> {
                    // Botte : fond jaune
                    gc.setFill(Color.GOLD);
                    gc.fillOval(px + cx - r, py + cx - r, r * 2, r * 2);
                    gc.setFill(Color.BLACK);
                    gc.setFont(Font.font("Arial", FontWeight.BOLD, tileSize * 0.45));
                    gc.setTextAlign(TextAlignment.CENTER);
                    gc.fillText("⚡", px + cx, py + cx + tileSize * 0.15);
                }
                case EXTRA_HEART -> {
                    // Cœur : fond rose
                    gc.setFill(Color.HOTPINK);
                    gc.fillOval(px + cx - r, py + cx - r, r * 2, r * 2);
                    gc.setFill(Color.WHITE);
                    gc.setFont(Font.font("Arial", FontWeight.BOLD, tileSize * 0.45));
                    gc.setTextAlign(TextAlignment.CENTER);
                    gc.fillText("♥", px + cx, py + cx + tileSize * 0.15);
                }
                case STAR -> {
                    // Étoile : fond bleu ciel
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

    // -----------------------------------------------------------------------
    // Bombe nucléaire — aspect au sol
    // -----------------------------------------------------------------------

    private void drawNuclearBombIdle(GraphicsContext gc, NuclearBomb nuke, long nowMs) {
        if (nuke == null || nuke.hasExploded()) return;
        double px = nuke.getX() * tileSize;
        double py = nuke.getY() * tileSize;
        double cx = tileSize * 0.5;
        double r  = tileSize * 0.4;

        // Clignoter en rouge si activée
        Color col = Color.DARKORANGE;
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

    // -----------------------------------------------------------------------
    // Compte à rebours nucléaire (HUD en haut au centre)
    // -----------------------------------------------------------------------

    private void drawNuclearCountdown(GraphicsContext gc, NuclearBomb nuke, long nowMs) {
        if (nuke == null || !nuke.isActivated() || nuke.hasExploded()) return;

        long remainMs = nuke.getCountdownRemainingMs(nowMs);
        double seconds = remainMs / 1000.0;

        // Clignoter le fond quand < 2 s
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
        gc.fillText(String.format("☢ DANGER — %.1f s ☢", seconds),
                    canvasWidth() / 2.0, by + 22);
    }

    // -----------------------------------------------------------------------
    // Explosions
    // -----------------------------------------------------------------------

    private void drawExplosions(GraphicsContext gc, List<? extends Explosion> explosions, long nowMs) {
        for (Explosion exp : explosions) {
            int frame   = 0;
            int variant = 0;
            if (exp instanceof ExplosionView ev) {
                frame   = ev.getCurrentFrame(nowMs);
                variant = ev.getVariant();
            }
            Image img = sprites.getExplosion(variant, frame);
            for (int[] cell : exp.getAffectedCells()) {
                drawSprite(gc, img, cell[0] * tileSize, cell[1] * tileSize);
            }
        }
    }

    // -----------------------------------------------------------------------
    // Bombes
    // -----------------------------------------------------------------------

    private void drawBombs(GraphicsContext gc, List<? extends Bomb> bombs, long nowMs) {
        for (Bomb b : bombs) {
            if (b.hasExploded()) continue;
            int frame = 0;
            if (b instanceof BombView bv) {
                frame = bv.getCurrentFrame(nowMs);
            }
            drawSprite(gc, sprites.getBomb(frame), b.getX() * tileSize, b.getY() * tileSize);
        }
    }

    // -----------------------------------------------------------------------
    // Joueurs
    // -----------------------------------------------------------------------

    private void drawPlayers(GraphicsContext gc, List<? extends Player> players, long nowMs) {
        for (Player p : players) {
            if (p instanceof PlayerView pv) {
                double vx = pv.getVisualX(tileSize);
                double vy = pv.getVisualY(tileSize);
                if (!p.isAlive()) {
                    Image death = sprites.getCharacterDeath(pv.getCharId(), pv.getDeathFrame(nowMs));
                    if (death != null) drawSprite(gc, death, vx, vy);
                    else              drawDeathCross(gc, vx, vy);
                    continue;
                }

                // Clignotement pendant l'invincibilité
                if (!pv.isVisibleThisFrame(nowMs)) continue;

                // Halo doré si étoile active
                if (p.isInvincible() && !pv.wasDamagedThisTick()) {
                    gc.setFill(Color.rgb(255, 215, 0, 0.30));
                    gc.fillOval(vx - 2, vy - 2, tileSize + 4, tileSize + 4);
                }

                Image img = pv.isWalking()
                    ? sprites.getCharacterWalking(pv.getCharId(), pv.getLastDir(), pv.getSpriteFrame())
                    : sprites.getCharacterWalking(pv.getCharId(), pv.getLastDir(), 0);
                if (img != null) drawSprite(gc, img, vx, vy);

                // Halo bleu si boost de vitesse
                if (p.isSpeedBoosted()) {
                    gc.setStroke(Color.rgb(0, 200, 255, 0.60));
                    gc.setLineWidth(2);
                    gc.strokeOval(vx + 1, vy + 1, tileSize - 2, tileSize - 2);
                }
            } else {
                // Fallback si Player brut (mode test sans View)
                if (!p.isAlive()) {
                    drawDeathCross(gc, p.getX() * tileSize, p.getY() * tileSize);
                    continue;
                }
                Image img = sprites.getCharacterIdle(0);
                if (img != null) drawSprite(gc, img, p.getX() * tileSize, p.getY() * tileSize);
            }
        }
    }

    private void drawDeathCross(GraphicsContext gc, double px, double py) {
        gc.setStroke(Color.RED);
        gc.setLineWidth(3);
        double margin = Math.max(2, tileSize * 0.15);
        gc.strokeLine(px + margin, py + margin, px + tileSize - margin, py + tileSize - margin);
        gc.strokeLine(px + tileSize - margin, py + margin, px + margin, py + tileSize - margin);
    }

    // -----------------------------------------------------------------------
    // HUD
    // -----------------------------------------------------------------------

    public void setWon(boolean won)           { this.won = won; }
    public void setLocalPlayerId(int playerId) { this.localPlayerId = playerId; }

    /** Overlay victoire : assombrit légèrement et centre win.gif par-dessus tout. */
    private void drawWinOverlay(GraphicsContext gc) {
        gc.setFill(Color.rgb(0, 0, 0, 0.35));
        gc.fillRect(0, 0, canvasWidth(), canvasHeight());
        Image img = sprites.getWinImage();
        double x = (canvasWidth()  - img.getWidth())  / 2.0;
        double y = (canvasHeight() - img.getHeight()) / 2.0;
        gc.drawImage(img, x, y);
    }

    /** Overlay dessiné par-dessus le jeu : cœurs en haut à gauche, bombes en haut à droite. */
    private void drawOverlay(GraphicsContext gc, List<? extends Player> players) {
        if (players.isEmpty()) return;
        Player p = null;
        if (localPlayerId >= 0) {
            for (Player pl : players) {
                if (pl.getId() == localPlayerId) { p = pl; break; }
            }
        }
        if (p == null) p = players.get(0);

        int pad = 6; // padding interne de la pastille
        int top = 8; // marge depuis le bord du canvas

        // --- Cœurs (haut gauche) ---
        int heartsW = p.getMaxHp() * (ICON + ICON_GAP) - ICON_GAP;
        gc.setFill(Color.rgb(0, 0, 0, 0.55));
        gc.fillRoundRect(top - pad, top - pad, heartsW + pad * 2, ICON + pad * 2, 10, 10);
        int x = top;
        for (int i = 0; i < p.getMaxHp(); i++) {
            Image heart = i < p.getHp() ? sprites.getHeartFull() : sprites.getHeartEmpty();
            gc.drawImage(heart, x, top, ICON, ICON);
            x += ICON + ICON_GAP;
        }

        // --- Bombes disponibles (haut droite) ---
        int available = p.getAvailableBombs();
        if (available > 0) {
            int bombsW = available * (ICON + ICON_GAP) - ICON_GAP;
            int bx     = canvasWidth() - top - bombsW;
            gc.setFill(Color.rgb(0, 0, 0, 0.55));
            gc.fillRoundRect(bx - pad, top - pad, bombsW + pad * 2, ICON + pad * 2, 10, 10);
            for (int i = 0; i < available; i++) {
                gc.drawImage(sprites.getBomb(0), bx, top, ICON, ICON);
                bx += ICON + ICON_GAP;
            }
        }

        // --- Icônes de buff actifs (milieu haut) ---
        drawActiveBuffs(gc, p, top);
    }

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

    // -----------------------------------------------------------------------
    // Utilitaire
    // -----------------------------------------------------------------------

    private void drawSprite(GraphicsContext gc, Image img, double px, double py) {
        gc.drawImage(img, px, py, tileSize, tileSize);
    }
}
