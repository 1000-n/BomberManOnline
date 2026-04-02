package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

/**
 * The concrete implementation of the classic/default visual theme.
 * <p>
 * <b>Pedagogical Note - Delegation (Composition over Inheritance):</b>
 * Instead of containing the complex logic to parse sprite sheets and load files from the disk,
 * this class simply implements the {@link ThemePack} interface and <b>delegates</b> the actual
 * heavy lifting to a private {@link SpriteLoader} instance. This keeps the theme configuration
 * perfectly separated from the file I/O logic.
 *
 */
public class DefaultThemePack implements ThemePack {

    /** The underlying utility responsible for extracting individual images from the master sprite sheets. */
    private final SpriteLoader sprites = new SpriteLoader();

    /** @return The internal programmatic identifier used to register and select this theme. */
    @Override public String id()    { return "default"; }

    /** @return The human-readable name displayed in the UI dropdown menus. */
    @Override public String label() { return "Classique"; }

    // -----------------------------------------------------------------------
    // Terrain Sprites
    // -----------------------------------------------------------------------

    /**
     * Retrieves a specific ground texture.
     * @param variant A calculated integer to pick different grass/floor tiles to prevent visual repetition.
     */
    @Override public Image ground(int variant)           { return sprites.getGround(variant); }

    /**
     * Retrieves the solid, indestructible wall texture.
     * @param border If true, returns the darker outer-boundary wall (variant 4). If false,
     * returns an inner solid block (variant 8).
     */
    @Override public Image wallSolid(boolean border)     { return sprites.getWall(border ? 4 : 8); }

    /** Retrieves the destructible brick wall texture. */
    @Override public Image wallBreakable()               { return sprites.getWall(3); }

    // -----------------------------------------------------------------------
    // Entity & Physics Sprites
    // -----------------------------------------------------------------------

    /**
     * Retrieves the specific animation frame for a ticking bomb.
     * @param frame The interpolated animation index (e.g., 0 for fresh, higher for about to explode).
     */
    @Override public Image bomb(int frame)               { return sprites.getBomb(frame); }

    /**
     * Retrieves a specific frame of an explosion animation.
     * @param variant The color palette of the explosion (linked to the player who dropped the bomb).
     * @param f       The chronological frame of the explosion (from initial burst to fading smoke).
     */
    @Override public Image explosion(int variant, int f) { return sprites.getExplosion(variant, f); }

    // -----------------------------------------------------------------------
    // Character Sprites
    // -----------------------------------------------------------------------

    /**
     * Retrieves the correct walking sprite based on the character model, facing direction, and animation cycle.
     */
    @Override
    public Image characterWalking(int charId, Direction dir, int frame) {
        return sprites.getCharacterWalking(charId, dir, frame);
    }

    /**
     * Retrieves the sequential death animation frames for a player.
     */
    @Override
    public Image characterDeath(int charId, int frame) {
        return sprites.getCharacterDeath(charId, frame);
    }

    /** Retrieves the default forward-facing, non-moving sprite for a character. */
    @Override public Image characterIdle(int charId) { return sprites.getCharacterIdle(charId); }

    // -----------------------------------------------------------------------
    // HUD & UI Sprites
    // -----------------------------------------------------------------------

    @Override public Image heartFull()  { return sprites.getHeartFull();  }
    @Override public Image heartEmpty() { return sprites.getHeartEmpty(); }
    @Override public Image winImage()   { return sprites.getWinImage();   }
}