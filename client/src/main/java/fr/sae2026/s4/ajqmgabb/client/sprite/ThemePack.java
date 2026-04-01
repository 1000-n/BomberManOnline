package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

/**
 * Contrat d'un pack de thème visuel.
 *
 * Implémenté par {@link DefaultThemePack} (sprites classiques) et
 * {@link JacquierThemePack} (Peugeot 106, trottoirs, roues, parpin).
 */
public interface ThemePack {

    String id();
    String label();

    /** Tuile de sol (variant 1-based, stable par position). */
    Image ground(int variant);

    /** Mur solide. {@code border = true} pour les bords de la carte. */
    Image wallSolid(boolean border);

    /** Mur destructible. */
    Image wallBreakable();

    /** Sprite de bombe (frame 0-based). */
    Image bomb(int frame);

    /** Sprite d'explosion (variant 0-based, frame 0-based). */
    Image explosion(int variant, int frame);

    Image characterWalking(int charId, Direction dir, int frame);
    Image characterDeath(int charId, int frame);
    Image characterIdle(int charId);

    Image heartFull();
    Image heartEmpty();
    Image winImage();
}
