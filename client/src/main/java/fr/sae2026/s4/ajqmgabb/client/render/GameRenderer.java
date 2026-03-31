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
import javafx.scene.text.Font;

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

    private static final int TILE = 48;
    private static final int HUD_HEIGHT = 54;

    private final SpriteLoader sprites;
    private final int mazeW;
    private final int mazeH;

    /** Variants stables par case — calculés une seule fois à la construction. */
    private final int[][] groundVariant;
    private final int[][] wallVariant;

    public GameRenderer(Maze maze) {
        this.sprites = new SpriteLoader();
        this.mazeW   = maze.getWidth();
        this.mazeH   = maze.getHeight();
        this.groundVariant = new int[mazeW][mazeH];
        this.wallVariant   = new int[mazeW][mazeH];
        for (int x = 0; x < mazeW; x++) {
            for (int y = 0; y < mazeH; y++) {
                groundVariant[x][y] = ((x * 7 + y * 13) % 6) + 1; // 1-6
                wallVariant[x][y]   = ((x * 11 + y * 5) % 8) + 1; // 1-8
            }
        }
    }

    public int canvasWidth()  { return mazeW * TILE; }
    public int canvasHeight() { return mazeH * TILE + HUD_HEIGHT; }
    public int getTile()      { return TILE; }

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
        drawHud(gc, players);
    }

    // -----------------------------------------------------------------------
    // Sol et murs
    // -----------------------------------------------------------------------

    private void drawMaze(GraphicsContext gc, Maze maze) {
        for (int x = 0; x < mazeW; x++) {
            for (int y = 0; y < mazeH; y++) {
                CellType type = maze.getCell(x, y).getType();
                int px = x * TILE, py = y * TILE;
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
                drawSprite(gc, img, cell[0] * TILE, cell[1] * TILE);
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
            drawSprite(gc, sprites.getBomb(frame), b.getX() * TILE, b.getY() * TILE);
        }
    }

    // -----------------------------------------------------------------------
    // Joueurs
    // -----------------------------------------------------------------------

    private void drawPlayers(GraphicsContext gc, List<? extends Player> players, long nowMs) {
        for (Player p : players) {
            if (p instanceof PlayerView pv) {
                double vx = pv.getVisualX();
                double vy = pv.getVisualY();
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
                    drawDeathCross(gc, p.getX() * TILE, p.getY() * TILE);
                    continue;
                }
                Image img = sprites.getCharacterIdle(0);
                if (img != null) drawSprite(gc, img, p.getX() * TILE, p.getY() * TILE);
            }
        }
    }

    private void drawDeathCross(GraphicsContext gc, double px, double py) {
        gc.setStroke(Color.RED);
        gc.setLineWidth(3);
        gc.strokeLine(px + 6, py + 6, px + TILE - 6, py + TILE - 6);
        gc.strokeLine(px + TILE - 6, py + 6, px + 6, py + TILE - 6);
    }

    // -----------------------------------------------------------------------
    // HUD
    // -----------------------------------------------------------------------

    private void drawHud(GraphicsContext gc, List<? extends Player> players) {
        int hudY = mazeH * TILE;
        gc.setFill(Color.web("#1a1a2e"));
        gc.fillRect(0, hudY, canvasWidth(), HUD_HEIGHT);

        gc.setFont(Font.font("Monospaced", 15));
        int col = 10;
        for (Player p : players) {
            String hp    = "PV " + p.getHp() + "/" + p.getMaxHp();
            String bombs = "B " + p.getAvailableBombs() + "/" + p.getMaxBombs();
            String label = "#" + p.getId() + "  " + hp + "  " + bombs;
            gc.setFill(p.isAlive() ? Color.WHITE : Color.GRAY);
            gc.fillText(label, col, hudY + 32);
            col += 220;
        }

        // Aide contrôles
        gc.setFill(Color.web("#888888"));
        gc.setFont(Font.font("Monospaced", 11));
        gc.fillText("Flèches : déplacer   Espace : bombe", 10, hudY + 48);
    }

    // -----------------------------------------------------------------------
    // Utilitaire
    // -----------------------------------------------------------------------

    private void drawSprite(GraphicsContext gc, Image img, double px, double py) {
        gc.drawImage(img, px, py, TILE, TILE);
    }
}
