package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.Bomb;
import javafx.scene.image.Image;

import java.util.List;

/**
 * Décorateur visuel du {@link Bomb} — gère l'animation de la bombe.
 *
 * <p>Pattern : <b>Décorateur</b></p>
 */
public class BombView {

    private final Bomb model;
    private List<Image> sprites;
    private int spriteIndex = 0;

    public BombView(Bomb model, List<Image> sprites) {
        this.model = model;
        this.sprites = sprites;
    }

    public void update() {
        if (!sprites.isEmpty()) {
            spriteIndex = (spriteIndex + 1) % sprites.size();
        }
    }

    public Image getCurrentSprite() {
        return sprites.isEmpty() ? null : sprites.get(spriteIndex);
    }

    public Bomb getModel() { return model; }
}
