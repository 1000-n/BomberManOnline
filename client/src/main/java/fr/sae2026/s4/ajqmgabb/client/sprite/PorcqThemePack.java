package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

/**
 * The "Tour de France — Porcq Mode" visual theme implementation.
 * <p>
 * This theme replaces standard assets with cycling-themed visuals:
 * <ul>
 * <li><b>Players:</b> Cyclists with different jerseys (Yellow, Green, White, Polka Dot).</li>
 * <li><b>Walls:</b> Race barriers (Solid red/white or directional chevrons).</li>
 * <li><b>Ground:</b> Asphalt road textures.</li>
 * <li><b>Bombs:</b> The character "M. Porcq", whose facial expression changes as the explosion nears.</li>
 * </ul>
 * <p>
 * <b>Pedagogical Note - State-Based Animation:</b> This class demonstrates how to map a
 * high-frequency animation (28 frames of a fuse) to a lower-frequency visual state (4 facial
 * expressions) using integer division.
 */
public class PorcqThemePack implements ThemePack {

    /** The four distinct cycling jerseys assigned based on player IDs. */
    private static final String[] JERSEYS = {"jaune", "vert", "blanc", "pois"};

    /** Primary loader targeting the "porcq_mode" asset directory. */
    private final SpriteLoader porcq = new SpriteLoader("porcq_mode");

    /** Fallback loader for shared HUD elements (hearts, victory screen) from the default theme. */
    private final SpriteLoader def   = new SpriteLoader();

    @Override public String id()    { return "porcq"; }
    @Override public String label() { return "Tour de France \uD83D\uDEB4"; }

    /**
     * Determines the jersey color for a character.
     * Maps the character ID to the JERSEYS array using modulo to ensure a valid index.
     *
     * @param charId The unique ID of the player.
     * @return The jersey color string (e.g., "jaune").
     */
    private String jersey(int charId) {
        return JERSEYS[Math.abs(charId) % JERSEYS.length];
    }

    // -----------------------------------------------------------------------
    // Ground and Obstacles
    // -----------------------------------------------------------------------

    @Override
    public Image ground(int variant) {
        // Reuses asphalt textures from the default ground set
        return def.load("ground/ground_06.png");
    }

    @Override
    public Image wallSolid(boolean border) {
        return porcq.load("wall_solid.png"); // Red/white barrier
    }

    @Override
    public Image wallBreakable() {
        return porcq.load("wall_breakable.png"); // Chevron barrier
    }

    // -----------------------------------------------------------------------
    // Bomb Logic — Mr. Porcq's Expressions
    // -----------------------------------------------------------------------

    /**
     * Retrieves the bomb sprite, which in this theme is Mr. Porcq's head.
     * <p>
     * <b>Implementation Detail:</b> The animation consists of 28 frames. By dividing
     * the current {@code frame} by 7, we obtain 4 distinct indices (0, 1, 2, 3).
     * As the fuse ticks down, Mr. Porcq transitions from a serious expression to a
     * hilariously joyful one just before detonation.
     *
     * @param frame The current animation frame (0-27).
     * @return The image corresponding to the current emotional state.
     */
    @Override
    public Image bomb(int frame) {
        int expr = Math.min(frame / 7, 3);
        return porcq.load("bomb_" + expr + ".png");
    }

    // -----------------------------------------------------------------------
    // Explosions
    // -----------------------------------------------------------------------

    @Override
    public Image explosion(int variant, int frame) {
        return porcq.load("explosion_" + (frame % 2) + ".png");
    }

    // -----------------------------------------------------------------------
    // Character Sprites (Cyclists)
    // -----------------------------------------------------------------------

    /**
     * Retrieves the cyclist sprite based on direction and jersey color.
     */
    @Override
    public Image characterWalking(int charId, Direction dir, int frame) {
        String j = jersey(charId);
        return switch (dir) {
            case UP    -> porcq.load("cyclists/" + j + "_N.png");
            case DOWN  -> porcq.load("cyclists/" + j + "_S.png");
            case RIGHT -> porcq.load("cyclists/" + j + "_E.png");
            case LEFT  -> porcq.load("cyclists/" + j + "_W.png");
        };
    }

    /** Returns the static front-facing sprite for the death state. */
    @Override
    public Image characterDeath(int charId, int frame) {
        return porcq.load("cyclists/" + jersey(charId) + "_S.png");
    }

    /** Returns the static front-facing sprite for the idle state. */
    @Override
    public Image characterIdle(int charId) {
        return porcq.load("cyclists/" + jersey(charId) + "_S.png");
    }

    // -----------------------------------------------------------------------
    // Shared UI Elements
    // -----------------------------------------------------------------------

    @Override public Image heartFull()  { return def.getHeartFull();  }
    @Override public Image heartEmpty() { return def.getHeartEmpty(); }
    @Override public Image winImage()   { return def.getWinImage();   }
}