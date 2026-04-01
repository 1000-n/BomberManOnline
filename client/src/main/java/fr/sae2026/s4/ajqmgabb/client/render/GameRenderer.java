package fr.sae2026.s4.ajqmgabb.client.render;

import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.sprite.SpriteLoader;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Explosion;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

import java.util.List;

/**
 * Sépare tout le rendu de la logique de jeu dans App.
 *
 * Ordre de dessin (painter's algorithm — du fond vers le dessus) :
 *  1. Sol (ground variant aléatoire par cellule, stable via seed x+y)
 *  2. Murs (block variant stable)
 *  3. Explosions animées
 *  4. Bombes animées (mèche)
 *  5. Joueurs (sprites directionnels ou idle)
 *  6. HUD
 *
 * Le renderer ne connaît que les interfaces des entités communes.
 * Il utilise instanceof pour accéder aux propriétés visuelles des View
 * uniquement quand elles sont disponibles (fallback géométrique sinon).
 */
public class GameRenderer {

    private static final int HUD_HEIGHT = 54;
    private static final int ICON     = 32; // taille des icônes HUD
    private static final int ICON_GAP =  4; // espace entre icônes

    private final SpriteLoader sprites;
    private final int mazeW;
    private final int mazeH;
    private final int tileSize;
    private boolean won         = false;
    private int     localPlayerId = -1; // -1 = utiliser index 0 (mode hors ligne)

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

    // -----------------------------------------------------------------------
    // Entrée principale appelée depuis AnimationTimer
    // -----------------------------------------------------------------------

    public void render(GraphicsContext gc, Maze maze,
                       List<? extends Player>    players,
                       List<? extends Bomb>       bombs,
                       List<? extends Explosion>  explosions,
                       long nowMs) {

        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, canvasWidth(), canvasHeight());

        drawMaze(gc, maze);
        drawExplosions(gc, explosions, nowMs);
        drawBombs(gc, bombs, nowMs);
        drawPlayers(gc, players, nowMs);
        drawOverlay(gc, players);
        if (won) drawWinOverlay(gc);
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
                Image img = pv.isWalking()
                    ? sprites.getCharacterWalking(pv.getCharId(), pv.getLastDir(), pv.getSpriteFrame())
                    : sprites.getCharacterWalking(pv.getCharId(), pv.getLastDir(), 0);
                if (img != null) drawSprite(gc, img, vx, vy);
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
        // Marge dynamique pour que cela s'adapte à la taille de la case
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
    }

    // -----------------------------------------------------------------------
    // Utilitaire
    // -----------------------------------------------------------------------

    private void drawSprite(GraphicsContext gc, Image img, double px, double py) {
        gc.drawImage(img, px, py, tileSize, tileSize);
    }
}
