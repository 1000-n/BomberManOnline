package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Explosion;

/**
 * Décorateur (héritage) d'Explosion côté client.
 *
 * Ajoute deux informations visuelles absentes du modèle serveur :
 *  - variant : indice de couleur (0-7) selon le joueur propriétaire
 *  - getCurrentFrame() : interpole le frame sprite sur la durée de l'explosion
 *
 * Construit à partir d'une Explosion existante (créée par Bomb.explode())
 * pour ne pas dupliquer la logique de calcul des cellules touchées.
 */
public class ExplosionView extends Explosion {

    private static final int TOTAL_FRAMES = 14; // explosion_*_0 … explosion_*_13

    private final int variant; // 0-7

    public ExplosionView(Explosion source, int variant) {
        super(source.getAffectedCells(), source.getCreatedAt(), source.getDurationMs());
        this.variant = variant % 8;
    }

    /**
     * Retourne l'index de frame (0-13) en fonction du temps écoulé.
     * Le premier frame est affiché au début, le dernier juste avant la fin.
     */
    public int getCurrentFrame(long nowMs) {
        long elapsed  = Math.min(nowMs - getCreatedAt(), getDurationMs() - 1);
        double ratio  = (double) elapsed / getDurationMs();
        return (int) (ratio * TOTAL_FRAMES);
    }

    public int getVariant() { return variant; }
}
