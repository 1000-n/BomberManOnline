package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.List;

/**
 * Décorateur (héritage) de Player côté client.
 *
 * Animation de marche :
 *  isWalking est vrai tant que la position visuelle n'a pas rejoint la cible,
 *  c'est-à-dire pendant toute la durée du glissement pixel (~120 ms par case).
 *  Les frames (0-1-2) s'enchaînent toutes les FRAME_DURATION_MS = 40 ms,
 *  ce qui donne exactement un cycle complet par case parcourue.
 *
 * Mécanisme de threshold :
 *  setPosition() compare la distance visuelle/cible :
 *   - ≤ THRESHOLD_PX → glissement fluide + lastDir inféré du vecteur de déplacement
 *   - > THRESHOLD_PX → téléportation immédiate
 *
 * Animation de mort :
 *  deathStartMs est enregistré au premier tick !isAlive().
 *  getDeathFrame() retourne la frame courante (0-2), bloquée sur 2 en fin.
 */
public class PlayerView extends Player {

    private static final double THRESHOLD_GRID = 1.5;
    private static final double SLIDE_SPEED_GRID_MS = 1.0 / 120.0;

    /**
     * Durée d'une frame de marche. Le glissement d'une case dure
     * TILE / SLIDE_SPEED = 48 / 0.40 = 120 ms. Avec 3 frames à 40 ms
     * on obtient exactement un cycle complet par case parcourue.
     */
    private static final long   FRAME_DURATION_MS = 40L;
    private static final long   DEATH_FRAME_MS    = 150L;
    private static final int    DEATH_FRAMES      = 2;

    private final int charId;
    private Direction lastDir     = Direction.DOWN;
    private int       spriteFrame = 0;
    private boolean   isWalking   = false;
    private long      lastFrameMs = 0;

    private double  visualX;
    private double  visualY;
    private double  targetX;
    private double  targetY;
    private long    lastUpdateMs = -1L;
    private long    deathStartMs = -1L;

    /** HP au tick précédent — pour détecter un dégât dans update(). */
    private int  prevHp = -1;
    /** true si le joueur a pris un dégât depuis le dernier update(). */
    private boolean damagedThisTick = false;

    public PlayerView(int id, int x, int y, int charId) {
        super(id, x, y);
        this.charId  = charId;
        this.visualX = x;
        this.visualY = y;
        this.targetX = x;
        this.targetY = y;
    }

    // -----------------------------------------------------------------------
    // Surcharges
    // -----------------------------------------------------------------------

    /**
     * Mise à jour de position autoritaire (serveur ou init).
     * Infère lastDir depuis le vecteur de déplacement, puis applique le threshold.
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

            // Déduire la direction pour orienter le sprite (mode en ligne)
            if (Math.abs(dx) >= Math.abs(dy)) {
                lastDir = dx > 0 ? Direction.RIGHT : Direction.LEFT;
            } else {
                lastDir = dy > 0 ? Direction.DOWN : Direction.UP;
            }
        }
        targetX = gx;
        targetY = gy;
    }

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

    @Override
    public BombView placeBomb(long nowMs) {
        Bomb b = super.placeBomb(nowMs);
        if (b == null) return null;
        return new BombView(getX(), getY(), this, getBombRange(), nowMs, charId % 8);
    }

    @Override
    public void update(long nowMs) {
        // Détecter si un dégât a été encaissé depuis le dernier tick
        if (prevHp < 0) prevHp = getHp();
        damagedThisTick = getHp() < prevHp;
        prevHp = getHp();

        super.update(nowMs);

        // Avance la position visuelle vers la cible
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

        // isWalking vrai tant que la position visuelle n'a pas rejoint la cible
        double dvx = targetX - visualX;
        double dvy = targetY - visualY;
        isWalking = dvx * dvx + dvy * dvy > 0.0001;

        // Avance la frame d'animation pendant le glissement
        if (isWalking && nowMs - lastFrameMs >= FRAME_DURATION_MS) {
            spriteFrame = (spriteFrame + 1) % 3;
            lastFrameMs = nowMs;
        }

        if (!isAlive() && deathStartMs < 0) deathStartMs = nowMs;
    }

    // -----------------------------------------------------------------------
    // Accesseurs visuels
    // -----------------------------------------------------------------------

    /** Mise à jour serveur autoritaire (mode en ligne) : position + PV. */
    public void syncFromServer(int x, int y, int hp) {
        setPosition(x, y);
        setHp(hp);
    }

    public int       getCharId()     { return charId; }
    public Direction getLastDir()    { return lastDir; }
    public int       getSpriteFrame() { return spriteFrame; }
    public boolean   isWalking()      { return isWalking; }
    public double    getVisualX(int tileSize) { return visualX * tileSize; }
    public double    getVisualY(int tileSize) { return visualY * tileSize; }


    public int getDeathFrame(long nowMs) {
        if (deathStartMs < 0) return 0;
        return (int) Math.min(DEATH_FRAMES - 1, (nowMs - deathStartMs) / DEATH_FRAME_MS);
    }

    /** true si le joueur a encaissé un dégât dans le tick courant. */
    public boolean wasDamagedThisTick() { return damagedThisTick; }

    /**
     * Retourne true si le sprite doit être affiché cette frame (clignotement
     * pendant l'invincibilité : visible 100 ms, invisible 100 ms).
     */
    public boolean isVisibleThisFrame(long nowMs) {
        if (!isInvincible()) return true;
        return (nowMs / 100) % 2 == 0;
    }
}
