package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.Player;
import javafx.scene.image.Image;

import java.util.List;

/**
 * Décorateur visuel du {@link Player} — ajoute les données d'animation côté client.
 * Le serveur ne connaît pas cette classe (pas de données inutiles côté serveur).
 *
 * <p>Pattern : <b>Décorateur</b></p>
 *
 * <p>À chaque appel de {@link #update()}, l'index du sprite courant avance.
 * Une fois la fin de la liste atteinte, le cycle recommence.</p>
 */
public class PlayerView {

    private final Player model;
    private List<Image> sprites;
    private int spriteIndex = 0;

    // Position interpolée pour l'animation de déplacement (threshold)
    private double renderX;
    private double renderY;
    private static final double THRESHOLD = 2.0; // cases de distance max pour glisser

    public PlayerView(Player model, List<Image> sprites) {
        this.model = model;
        this.sprites = sprites;
        this.renderX = model.getX();
        this.renderY = model.getY();
    }

    /**
     * Avance d'une frame dans l'animation et met à jour la position rendue.
     * Appeler à chaque itération du modèle client.
     */
    public void update() {
        if (!sprites.isEmpty()) {
            spriteIndex = (spriteIndex + 1) % sprites.size();
        }
        interpolatePosition();
    }

    /**
     * Mécanisme de threshold : glisse vers la position réelle si l'écart est petit,
     * téléporte sinon (après déconnexion brève par exemple).
     */
    private void interpolatePosition() {
        double targetX = model.getX();
        double targetY = model.getY();
        double dist = Math.hypot(targetX - renderX, targetY - renderY);

        if (dist > THRESHOLD) {
            // Téléportation directe
            renderX = targetX;
            renderY = targetY;
        } else {
            // Glissement fluide (lerp)
            renderX += (targetX - renderX) * 0.3;
            renderY += (targetY - renderY) * 0.3;
        }
    }

    public Image getCurrentSprite() {
        return sprites.isEmpty() ? null : sprites.get(spriteIndex);
    }

    public void setSprites(List<Image> sprites) {
        this.sprites = sprites;
        this.spriteIndex = 0;
    }

    // Accès au modèle sous-jacent
    public Player getModel() { return model; }
    public double getRenderX() { return renderX; }
    public double getRenderY() { return renderY; }
}
