package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Player {

    public static final int  DEFAULT_MAX_HP      = 3;
    public static final int  DEFAULT_MAX_BOMBS    = 3;
    public static final int  DEFAULT_BOMB_RANGE   = 2;
    public static final long DEFAULT_RECHARGE_MS  = 1000L;

    /** Durée de l'invincibilité accordée après avoir encaissé un coup (1,5 s). */
    private static final long IFRAMES_MS = 1_500L;

    private final int id;
    private int hp;
    private final int maxHp;
    private int x;
    private int y;
    private int maxBombs;       // non-final : peut augmenter via kill reward
    private int availableBombs;
    private final int bombRange;
    private final long bombRechargeMs;
    private final List<Long> rechargeQueue = new ArrayList<>();

    /** Timestamp (ms) jusqu'auquel le joueur est invincible (iframes + étoile). */
    private long invincibleUntilMs = 0L;
    /** Timestamp (ms) jusqu'auquel le joueur bénéficie du boost de vitesse. */
    private long speedBoostUntilMs = 0L;

    public Player(int id, int x, int y) {
        this(id, x, y, DEFAULT_MAX_HP, DEFAULT_MAX_BOMBS, DEFAULT_BOMB_RANGE, DEFAULT_RECHARGE_MS);
    }

    public Player(int id, int x, int y, int maxHp, int maxBombs, int bombRange, long bombRechargeMs) {
        this.id = id; this.x = x; this.y = y;
        this.maxHp = maxHp; this.hp = maxHp;
        this.maxBombs = maxBombs; this.availableBombs = maxBombs;
        this.bombRange = bombRange; this.bombRechargeMs = bombRechargeMs;
    }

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

    /** Idem, avec vérification de collision joueur-joueur. */
    public boolean move(Direction dir, Maze maze, List<Bomb> activeBombs, List<Player> allPlayers) {
        int nx = x + dir.dx;
        int ny = y + dir.dy;
        for (Player p : allPlayers) {
            if (p != this && p.isAlive() && p.getX() == nx && p.getY() == ny) return false;
        }
        return move(dir, maze, activeBombs);
    }

    public Bomb placeBomb(long nowMs) {
        if (availableBombs <= 0) return null;
        availableBombs--;
        return new Bomb(x, y, this, bombRange, nowMs);
    }

    public void scheduleBombRecharge(long nowMs) {
        rechargeQueue.add(nowMs + bombRechargeMs);
    }

    /**
     * Inflige des dégâts. Sans effet si le joueur est invincible.
     * Si le joueur survit, accorde 1,5 s d'iframes automatiques.
     *
     * Utilise System.nanoTime()/1_000_000 pour être cohérent avec
     * l'AnimationTimer qui fournit nowMs = nanoTime/1_000_000.
     */
    public void takeDamage(int amount) {
        long nowMs = System.nanoTime() / 1_000_000;
        if (nowMs < invincibleUntilMs) return; // iframes ou étoile — ignorer
        hp = Math.max(0, hp - amount);
        if (hp > 0) {
            invincibleUntilMs = nowMs + IFRAMES_MS;
        }
    }

    /** Regagne des PV, plafonné au max. */
    public void gainHp(int amount) {
        hp = Math.min(maxHp, hp + amount);
    }

    /**
     * Récompense de kill : le joueur gagne un emplacement de bombe supplémentaire.
     * Appelé par Bomb.explode() quand un adversaire meurt sous sa bombe.
     */
    public void addBombSlot() {
        maxBombs++;
        availableBombs++;
    }

    /** Active le boost de vitesse jusqu'à {@code untilMs}. */
    public void activateSpeedBoost(long untilMs) {
        speedBoostUntilMs = Math.max(speedBoostUntilMs, untilMs);
    }

    /** Active l'invincibilité (étoile) jusqu'à {@code untilMs}. */
    public void activateStar(long untilMs) {
        invincibleUntilMs = Math.max(invincibleUntilMs, untilMs);
    }

    public boolean isInvincible() {
        return System.nanoTime() / 1_000_000 < invincibleUntilMs;
    }

    public boolean isSpeedBoosted() {
        return System.nanoTime() / 1_000_000 < speedBoostUntilMs;
    }

    public boolean isAlive() { return hp > 0; }

    /**
     * Synchronise la position et les PV depuis les données serveur.
     * Utilisé côté client en mode réseau pour appliquer le snapshot du serveur.
     */
    public void syncFromServer(int newX, int newY, int newHp) {
        this.x  = newX;
        this.y  = newY;
        this.hp = Math.max(0, newHp);
    }

    /** Mise à jour directe de position (mode en ligne — serveur autoritaire). */
    public void setPosition(int x, int y) { this.x = x; this.y = y; }
    /** Mise à jour directe des PV (mode en ligne — serveur autoritaire). */
    public void setHp(int hp) { this.hp = Math.max(0, hp); }
    /** Mise à jour directe des bombes disponibles (mode en ligne — serveur autoritaire). */
    public void setAvailableBombs(int n) { this.availableBombs = Math.max(0, n); }

    public int  getId()             { return id; }
    public int  getHp()             { return hp; }
    public int  getMaxHp()          { return maxHp; }
    public int  getX()              { return x; }
    public int  getY()              { return y; }
    public int  getMaxBombs()       { return maxBombs; }
    public int  getAvailableBombs() { return availableBombs; }
    public int  getBombRange()      { return bombRange; }
    public long getBombRechargeMs() { return bombRechargeMs; }
    /** Alias de getAvailableBombs() — utilisé par les stratégies IA. */
    public int  getBombCount()      { return availableBombs; }
}
