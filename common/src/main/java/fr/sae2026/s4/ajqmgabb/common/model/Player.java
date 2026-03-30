package fr.sae2026.s4.ajqmgabb.common.model;

import java.io.Serializable;

/**
 * Représente un joueur dans la partie (Model — MVC).
 * Partagé entre client et serveur via sérialisation.
 */
public class Player implements Serializable {

    private final int id;
    private final String pseudo;
    private int x;
    private int y;
    private int hp;
    private int bombCount;        // bombes actuellement posées
    private final int maxBombs;   // capacité maximale
    private final int explosionRadius;
    private boolean alive;

    public Player(int id, String pseudo, int x, int y, int hp, int maxBombs, int explosionRadius) {
        this.id = id;
        this.pseudo = pseudo;
        this.x = x;
        this.y = y;
        this.hp = hp;
        this.maxBombs = maxBombs;
        this.explosionRadius = explosionRadius;
        this.bombCount = 0;
        this.alive = true;
    }

    public boolean canPlaceBomb() {
        return alive && bombCount < maxBombs;
    }

    public void takeDamage() {
        if (hp > 0) hp--;
        if (hp == 0) alive = false;
    }

    public void incrementBombCount() { bombCount++; }
    public void decrementBombCount() { if (bombCount > 0) bombCount--; }

    // Getters / Setters
    public int getId() { return id; }
    public String getPseudo() { return pseudo; }
    public int getX() { return x; }
    public int getY() { return y; }
    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }
    public int getHp() { return hp; }
    public int getBombCount() { return bombCount; }
    public int getMaxBombs() { return maxBombs; }
    public int getExplosionRadius() { return explosionRadius; }
    public boolean isAlive() { return alive; }
    public void setAlive(boolean alive) { this.alive = alive; }
}
