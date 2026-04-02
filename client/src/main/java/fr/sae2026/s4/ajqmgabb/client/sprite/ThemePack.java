package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

/**
 * The formal contract for a visual theme pack within the application.
 * <p>
 * This interface is a key part of the <b>Strategy Design Pattern</b> used in the rendering engine.
 * By requiring all themes to implement these methods, the {@link fr.sae2026.s4.ajqmgabb.client.render.GameRenderer}
 * can draw the game world without knowing which specific theme is active.
 * <p>
 * <b>Implementations:</b>
 * <ul>
 * <li>{@link DefaultThemePack}: The classic Bomberman aesthetic.</li>
 * <li>{@link JacquierThemePack}: A humorous theme featuring Peugeot 106 cars and tires.</li>
 * <li>{@link PorcqThemePack}: A cycling-themed "Tour de France" skin.</li>
 * </ul>
 */
public interface ThemePack {

    /** @return The unique programmatic identifier for the theme (e.g., "default", "jacquier"). */
    String id();

    /** @return The human-readable label displayed in the configuration menus (e.g., "Classique"). */
    String label();

    // -----------------------------------------------------------------------
    // Terrain & Obstacles
    // -----------------------------------------------------------------------

    /**
     * Returns a ground/floor tile image.
     * @param variant A 1-based index used to select a specific visual variation of the ground
     * (e.g., different grass tufts) to prevent the map from looking repetitive.
     * @return The JavaFX Image for the ground.
     */
    Image ground(int variant);

    /**
     * Returns the image for an indestructible wall.
     * @param border {@code true} if the wall is part of the map's outer boundary,
     * allowing the theme to provide a distinct "border" look.
     * @return The JavaFX Image for the solid wall.
     */
    Image wallSolid(boolean border);

    /**
     * Returns the image for a destructible obstacle.
     * @return The JavaFX Image for the breakable wall.
     */
    Image wallBreakable();

    // -----------------------------------------------------------------------
    // Combat & Physics Entities
    // -----------------------------------------------------------------------

    /**
     * Returns a specific animation frame for a ticking bomb.
     * @param frame The 0-based index of the animation sequence (synchronized with the fuse timer).
     * @return The JavaFX Image of the bomb.
     */
    Image bomb(int frame);

    /**
     * Returns a specific animation frame for an explosion burst.
     * @param variant The color/type variant of the explosion (usually tied to a player ID).
     * @param frame   The 0-based index of the explosion animation (from burst to fade).
     * @return The JavaFX Image of the explosion.
     */
    Image explosion(int variant, int frame);

    // -----------------------------------------------------------------------
    // Character Animations
    // -----------------------------------------------------------------------

    /**
     * Retrieves the correct walking sprite for a character.
     * @param charId The visual model ID for the character.
     * @param dir    The direction the player is currently facing.
     * @param frame  The current step in the walking animation cycle.
     * @return The corresponding JavaFX Image.
     */
    Image characterWalking(int charId, Direction dir, int frame);

    /**
     * Retrieves the sequential frames for the player's death animation.
     * @param charId The visual model ID for the character.
     * @param frame  The current frame in the death sequence.
     * @return The corresponding JavaFX Image.
     */
    Image characterDeath(int charId, int frame);

    /**
     * Retrieves the default "idle" or standing sprite.
     * @param charId The visual model ID for the character.
     * @return The corresponding JavaFX Image.
     */
    Image characterIdle(int charId);

    // -----------------------------------------------------------------------
    // HUD & UI Elements
    // -----------------------------------------------------------------------

    /** @return The icon for a full health point. */
    Image heartFull();

    /** @return The icon for a lost health point. */
    Image heartEmpty();

    /** @return The full-screen overlay image displayed upon winning the match. */
    Image winImage();
}