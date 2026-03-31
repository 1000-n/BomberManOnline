package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Explosion;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.List;

/**
 * Décorateur (héritage) de Bomb côté client.
 *
 * Ajouts visuels :
 *  - explosionVariant : la couleur d'explosion liée au joueur poseur (charId % 8)
 *  - getCurrentFrame() : frame de la mèche (B_0 → B_19) en fonction du temps restant
 *
 * Les surcharges de update() et triggerChain() utilisent un retour covariant
 * (ExplosionView extend Explosion) pour propager le type visuel sans cast.
 * Toute la logique de jeu reste dans la classe mère Bomb.
 */
public class BombView extends Bomb {

    private static final int BOMB_FRAMES = 28; // B2_0 … B2_27

    private final int explosionVariant;

    public BombView(int x, int y, Player owner, int range, long nowMs, int explosionVariant) {
        super(x, y, owner, range, nowMs);
        this.explosionVariant = explosionVariant % 8;
    }

    // Retour covariant : ExplosionView est une Explosion, donc le contrat parent est respecté.
    @Override
    public ExplosionView update(long nowMs, Maze maze, List<Player> players) {
        Explosion exp = super.update(nowMs, maze, players);
        if (exp == null) return null;
        return new ExplosionView(exp, explosionVariant);
    }

    @Override
    public ExplosionView triggerChain(long nowMs, Maze maze, List<Player> players) {
        Explosion exp = super.triggerChain(nowMs, maze, players);
        if (exp == null) return null;
        return new ExplosionView(exp, explosionVariant);
    }

    /**
     * Frame de la bombe (0-19) : avance proportionnellement à la progression de la mèche.
     * B_0 = bombe fraîche, B_19 = juste avant l'explosion.
     */
    public int getCurrentFrame(long nowMs) {
        long elapsed = Math.min(nowMs - getPlacedAt(), getFuseDurationMs() - 1);
        double ratio = (double) elapsed / getFuseDurationMs();
        return (int) (ratio * BOMB_FRAMES);
    }

    public int getExplosionVariant() { return explosionVariant; }
}
