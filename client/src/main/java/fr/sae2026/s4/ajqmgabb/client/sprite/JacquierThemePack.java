package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

/**
 * An "Easter Egg" alternative visual theme known as "Mode Jacquier".
 * <p>
 * This class demonstrates the flexibility of the rendering engine. By implementing the
 * {@link ThemePack} interface, it completely replaces the traditional Bomberman aesthetic
 * with a custom, humorous Peugeot 106 car theme.
 * <ul>
 * <li><b>Players:</b> Peugeot 106 cars (Blue, Red, Gray, Black).</li>
 * <li><b>Destructible Walls:</b> Tires (Roues).</li>
 * <li><b>Indestructible Walls:</b> Cinderblocks (Parpaings).</li>
 * <li><b>Ground:</b> Sidewalk pavement (Trottoir).</li>
 * <li><b>Bombs:</b> <i>Also</i> Sidewalk pavement! This creates a deliberate "troll" mechanic
 * where placed bombs are completely camouflaged against the ground.</li>
 * </ul>
 */
public class JacquierThemePack implements ThemePack {

    /** The available car color variants mapped to character IDs. */
    private static final String[] COLORS = {"blue", "red", "gray", "black"};

    /** * The primary loader configured to specifically target the custom "jacquier_mode" sub-directory
     * for all the car and terrain assets.
     */
    private final SpriteLoader jaq = new SpriteLoader("jacquier_mode");

    /** * A secondary "fallback" loader targeting the root directory.
     * <b>Pedagogical Note:</b> This prevents unnecessary asset duplication. If the Jacquier theme
     * doesn't have custom UI icons (like health hearts or the victory screen), it simply delegates
     * the request to the default loader.
     */
    private final SpriteLoader def = new SpriteLoader();

    @Override public String id()    { return "jacquier"; }
    @Override public String label() { return "Mode Jacquier 106 \uD83D\uDE97"; }

    /**
     * Maps a raw character ID to one of the 4 available car colors.
     * The absolute value is used to safely handle any potentially negative IDs,
     * and the modulo operator ensures the index wraps cleanly within the array bounds.
     *
     * @param charId The network or local character ID.
     * @return The string prefix for the color (e.g., "blue").
     */
    private String color(int charId) {
        return COLORS[Math.abs(charId) % COLORS.length];
    }

    // -----------------------------------------------------------------------
    // Ground and Obstacles
    // -----------------------------------------------------------------------

    @Override
    public Image ground(int variant) {
        return jaq.load("ground.png"); // Sidewalk pavement
    }

    @Override
    public Image wallSolid(boolean border) {
        return jaq.load("wall_solid.png"); // Cinderblock
    }

    @Override
    public Image wallBreakable() {
        return jaq.load("wall_breakable.png"); // Tires
    }

    // -----------------------------------------------------------------------
    // Weapons and Effects
    // -----------------------------------------------------------------------

    /**
     * Retrieves the bomb sprite.
     * <p>
     * <b>Game Design Note:</b> In this specific theme, "bomb.png" is visually identical to
     * "ground.png". This forces players to rely entirely on memory and the fuse sound effect
     * to avoid explosions, drastically changing the gameplay experience without changing the physics.
     */
    @Override
    public Image bomb(int frame) {
        return jaq.load("bomb.png");
    }

    /**
     * Retrieves the explosion sprite.
     * Since this theme only provides 2 animation frames for explosions instead of the standard 14,
     * the modulo operator ({@code frame % 2}) safely toggles back and forth between 0 and 1.
     */
    @Override
    public Image explosion(int variant, int frame) {
        return jaq.load("explosion_" + (frame % 2) + ".png");
    }

    // -----------------------------------------------------------------------
    // Characters (Cars)
    // -----------------------------------------------------------------------

    /**
     * Retrieves the correct directional sprite for the car.
     * <p>
     * Note: Top-down cars only have lateral (East/West) animation frames (wheels turning).
     * Moving North or South simply returns a static sprite facing that direction.
     */
    @Override
    public Image characterWalking(int charId, Direction dir, int frame) {
        String c = color(charId);
        return switch (dir) {
            case UP    -> jaq.load("cars/" + c + "_N.png"); // Facing North
            case DOWN  -> jaq.load("cars/" + c + "_S.png"); // Facing South

            // Alternates between 0 and 1 for horizontal driving animation
            case RIGHT -> jaq.load("cars/" + c + "_E" + (frame % 2) + ".png");
            case LEFT  -> jaq.load("cars/" + c + "_W" + (frame % 2) + ".png");
        };
    }

    /**
     * Retrieves the death sprite.
     * This theme does not have a dedicated "destroyed car" animation. Instead,
     * it simply freezes the car in the forward-facing (South) position when the player dies.
     */
    @Override
    public Image characterDeath(int charId, int frame) {
        return jaq.load("cars/" + color(charId) + "_S.png");
    }

    /** Retrieves the default idle, forward-facing sprite. */
    @Override
    public Image characterIdle(int charId) {
        return jaq.load("cars/" + color(charId) + "_S.png");
    }

    // -----------------------------------------------------------------------
    // HUD — Shared with Default Theme
    // -----------------------------------------------------------------------

    // Delegates to the fallback loader to reuse standard UI elements.
    @Override public Image heartFull()  { return def.getHeartFull();  }
    @Override public Image heartEmpty() { return def.getHeartEmpty(); }
    @Override public Image winImage()   { return def.getWinImage();   }
}