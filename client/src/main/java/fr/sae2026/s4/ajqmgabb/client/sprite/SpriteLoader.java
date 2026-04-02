package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * A specialized utility class for loading and caching JavaFX {@link Image} sprites.
 * <p>
 * <b>Efficiency - The Caching Pattern:</b> Loading images from a disk or a network is an
 * expensive operation. This class uses a {@link HashMap} to store every loaded image.
 * If the game requests the same sprite twice, it is instantly returned from memory
 * rather than being re-read from the storage.
 * <p>
 * <b>Robustness - Heuristic Resolution:</b> To ensure the game runs in different
 * environments (IntelliJ, Eclipse, Command Line, or a JAR file), the loader searches
 * for assets in this specific order:
 * <ol>
 * <li><b>Classpath:</b> Inside the compiled resources (standard for Maven builds).</li>
 * <li><b>Relative Path (Client):</b> ../sprites/output/ (standard for multi-module projects).</li>
 * <li><b>Relative Path (Root):</b> sprites/output/ (standard for single-module execution).</li>
 * </ol>
 *
 */
public class SpriteLoader {

    /** The optional sub-folder prefix (e.g., "jacquier_mode/") used for alternative themes. */
    private final String prefix;

    /** The internal memory cache to prevent redundant I/O operations. */
    private final Map<String, Image> cache = new HashMap<>();

    /** * Default constructor: initializes the loader to point at the root sprite directory.
     */
    public SpriteLoader() {
        this("");
    }

    /**
     * Initializes the loader to target a specific sub-theme directory.
     *
     * @param subfolder The relative sub-directory inside sprites/output/.
     */
    public SpriteLoader(String subfolder) {
        this.prefix = subfolder.isEmpty() ? "" : subfolder + "/";
    }

    /** * The core loading logic.
     * It uses a sequence of checks to find the file and stores the result in the cache.
     * If the file is not found, it caches a 'null' value to prevent repeated error logging.
     * * @param relative The path of the sprite relative to the loader's base directory.
     * @return The JavaFX Image object, or null if the file could not be found.
     */
    Image load(String relative) {
        String key = prefix + relative;

        // Return instantly if the sprite is already in memory
        if (cache.containsKey(key)) return cache.get(key);

        // Attempt 1: Classpath (Standard Maven resource loading)
        var url = getClass().getResource("/sprites/output/" + key);
        if (url != null) {
            Image img = new Image(url.toExternalForm());
            cache.put(key, img);
            return img;
        }

        // Attempt 2: Filesystem (Executing from the 'client/' module directory)
        File f = new File("../sprites/output/" + key);
        if (f.exists()) {
            Image img = new Image(f.toURI().toString());
            cache.put(key, img);
            return img;
        }

        // Attempt 3: Filesystem (Executing from the project root)
        f = new File("sprites/output/" + key);
        if (f.exists()) {
            Image img = new Image(f.toURI().toString());
            cache.put(key, img);
            return img;
        }

        // Final Fallback: Log an error and cache the failure
        System.err.println("[SpriteLoader] Sprite introuvable : " + key);
        cache.put(key, null);
        return null;
    }

    // --- Character Sprite Helpers ---

    /**
     * Maps the game's logical direction and animation frame to the specific image file on disk.
     */
    public Image getCharacterWalking(int charId, Direction dir, int frame) {
        String code = switch (dir) {
            case UP    -> "N";
            case DOWN  -> "S";
            case LEFT  -> "W";
            case RIGHT -> "E";
        };
        return load("characters/" + charId + "/" + code + "_" + frame + ".png");
    }

    /** Retrieves the sequential death frame for a specific character. */
    public Image getCharacterDeath(int charId, int frame) {
        return load("characters/" + charId + "/D_" + frame + ".png");
    }

    /** Retrieves the default idle/resting frame for a specific character. */
    public Image getCharacterIdle(int charId) {
        return load("characters/" + charId + "/R_0.png");
    }

    // --- Object & Entity Helpers ---

    /** * Retrieves a bomb animation frame (B2_0 through B2_27).
     */
    public Image getBomb(int frame) {
        return load("bomb/B2_" + frame + ".png");
    }

    /** Retrieves the "full heart" icon for the HUD. */
    public Image getHeartFull()  { return load("life/heart_full.png"); }

    /** Retrieves the "empty heart" icon for the HUD. */
    public Image getHeartEmpty() { return load("life/heart_empty.png"); }

    /** Retrieves the victory screen graphic. */
    public Image getWinImage() { return load("win.gif"); }

    // --- Animation Logic for Explosions ---

    /** Maps different color variants to their maximum available animation frame count. */
    private static final int[] EXPLOSION_MAX_FRAME = {13, 13, 13, 13, 13, 13, 13, 12};

    /**
     * Retrieves a specific frame for an explosion.
     * * @param variant The color palette of the explosion.
     * @param frame   The current frame in the animation sequence.
     */
    public Image getExplosion(int variant, int frame) {
        int maxFrame = EXPLOSION_MAX_FRAME[variant % EXPLOSION_MAX_FRAME.length];
        return load("explosions/explosion_" + variant + "_" + Math.min(frame, maxFrame) + ".png");
    }

    // --- Terrain Helpers ---

    /** Retrieves a specific ground texture variation. */
    public Image getGround(int variant) {
        return load("ground/ground_05.png");
    }

    /** * Retrieves a specific wall block texture.
     * Uses String.format to correctly pad the variant number (e.g., 1 -> "01").
     */
    public Image getWall(int variant) {
        return load(String.format("walls/block_%02d.png", variant));
    }
}