package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.List;

/**
 * La dynamite nucléaire.
 *
 * Spawne automatiquement au centre exact de la map après 3 minutes de jeu.
 * Elle est déclenchée dès qu'un joueur marche dessus. Un compte à rebours
 * de {@value #COUNTDOWN_MS} ms démarre alors. À l'expiration, elle détruit
 * un cercle couvrant ~60 % de la surface de la map et tue tout joueur dans le rayon.
 *
 * Cycle de vie :
 *   tryActivate()  — appelé chaque tick ; déclenche si un joueur est dessus
 *   update()       — à appeler chaque tick ; retourne les cellules affectées
 *                    lors de l'explosion (null sinon)
 */
public class NuclearBomb {

    /** Délai entre l'activation et l'explosion (ms). */
    public static final long COUNTDOWN_MS = 5_000L;

    private final int x, y;
    private long activatedAt = -1L;
    private boolean exploded  = false;

    public NuclearBomb(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /** Crée la bombe nucléaire centrée sur le labyrinthe. */
    public static NuclearBomb spawnAtCenter(Maze maze) {
        return new NuclearBomb(maze.getWidth() / 2, maze.getHeight() / 2);
    }

    /**
     * Reconstruit un NuclearBomb côté client depuis un snapshot serveur.
     * {@code countdownRemainingMs} est recalculé pour que
     * {@link #getCountdownRemainingMs} retourne la valeur correcte.
     */
    public static NuclearBomb fromServerState(int x, int y, boolean activated, long countdownRemainingMs) {
        NuclearBomb nb = new NuclearBomb(x, y);
        if (activated) {
            long clientNow = System.nanoTime() / 1_000_000;
            nb.activatedAt = clientNow - (COUNTDOWN_MS - countdownRemainingMs);
        }
        return nb;
    }

    // -----------------------------------------------------------------------
    // Logique
    // -----------------------------------------------------------------------

    /**
     * Déclenche le compte à rebours si un joueur vivant se trouve sur la case.
     * Sans effet si déjà activée ou explosée.
     */
    public void tryActivate(List<Player> players, long nowMs) {
        if (activatedAt >= 0 || exploded) return;
        for (Player p : players) {
            if (p.isAlive() && p.getX() == x && p.getY() == y) {
                activatedAt = nowMs;
                return;
            }
        }
    }

    /**
     * Met à jour l'état. Retourne la liste des cellules de l'explosion si
     * elle vient de se produire, {@code null} sinon.
     */
    public List<int[]> update(long nowMs, Maze maze, List<Player> players) {
        if (exploded || activatedAt < 0) return null;
        if (nowMs - activatedAt < COUNTDOWN_MS) return null;
        exploded = true;
        return doExplode(maze, players);
    }

    private List<int[]> doExplode(Maze maze, List<Player> players) {
        int radius = computeRadius(maze.getWidth(), maze.getHeight());
        List<int[]> cells = new ArrayList<>();

        for (int cx = 0; cx < maze.getWidth(); cx++) {
            for (int cy = 0; cy < maze.getHeight(); cy++) {
                int dx = cx - x, dy = cy - y;
                if (dx * dx + dy * dy <= radius * radius) {
                    cells.add(new int[]{cx, cy});
                    if (maze.inBounds(cx, cy)) {
                        Cell cell = maze.getCell(cx, cy);
                        if (cell.getType() == CellType.DESTRUCTIBLE_WALL) {
                            cell.setType(CellType.FLOOR);
                        }
                    }
                }
            }
        }

        for (Player p : players) {
            if (!p.isAlive()) continue;
            int dx = p.getX() - x, dy = p.getY() - y;
            if (dx * dx + dy * dy <= radius * radius) {
                // Inflige 999 dégâts — contourne les iframes pour une mort garantie
                p.setHp(0);
            }
        }

        return cells;
    }

    /**
     * Rayon (en cases) pour couvrir ≈60 % de la surface : π·r² = 0.6·W·H.
     */
    private int computeRadius(int w, int h) {
        return (int) Math.round(Math.sqrt(0.6 * w * h / Math.PI));
    }

    // -----------------------------------------------------------------------
    // Accesseurs
    // -----------------------------------------------------------------------

    public boolean isActivated()  { return activatedAt >= 0; }
    public boolean hasExploded()  { return exploded; }
    public int     getX()         { return x; }
    public int     getY()         { return y; }

    /**
     * Millisecondes restantes avant l'explosion. Retourne
     * {@link #COUNTDOWN_MS} si pas encore activée, 0 après l'explosion.
     */
    public long getCountdownRemainingMs(long nowMs) {
        if (activatedAt < 0) return COUNTDOWN_MS;
        return Math.max(0, COUNTDOWN_MS - (nowMs - activatedAt));
    }
}
