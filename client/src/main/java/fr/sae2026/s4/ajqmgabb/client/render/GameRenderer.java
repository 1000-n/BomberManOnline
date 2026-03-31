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

    private static final int HUD_HEIGHT = 54;

    private final SpriteLoader sprites;
    private final int mazeW;
    private final int mazeH;
    private final int tileSize;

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
        drawHud(gc, players);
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
                        drawSprite(gc, sprites.getWall(wallVariant[x][y]), px, py);
                    }
                    case DESTRUCTIBLE_WALL -> {
                        drawSprite(gc, sprites.getGround(groundVariant[x][y]), px, py);
                        // Mur cassable : block_05 réservé à ça (légèrement différent)
                        drawSprite(gc, sprites.getWall(5), px, py);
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
                    drawSprite(gc, sprites.getCharacterDeath(pv.getCharId(), pv.getDeathFrame(nowMs)), vx, vy);
                    continue;
                }
                Image img = pv.isWalking()
                    ? sprites.getCharacterWalking(pv.getCharId(), pv.getLastDir(), pv.getSpriteFrame())
                    : sprites.getCharacterWalking(pv.getCharId(), pv.getLastDir(), 0);
                drawSprite(gc, img, vx, vy);
            } else {
                // Fallback si Player brut (mode test sans View)
                if (!p.isAlive()) {
                    drawDeathCross(gc, p.getX() * tileSize, p.getY() * tileSize);
                    continue;
                }
                drawSprite(gc, sprites.getCharacterIdle(0), p.getX() * tileSize, p.getY() * tileSize);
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

    private void drawHud(GraphicsContext gc, List<? extends Player> players) {
        int hudY = mazeH * tileSize;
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
        gc.drawImage(img, px, py, tileSize, tileSize);
    }
}
