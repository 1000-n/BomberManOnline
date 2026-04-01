package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Charge et met en cache les sprites JavaFX.
 *
 * Stratégie de chargement dans l'ordre :
 *  1. Classpath /sprites/output/[prefix]... (après mvn compile)
 *  2. Filesystem ../sprites/output/[prefix]... (workdir = module client/)
 *  3. Filesystem sprites/output/[prefix]...   (workdir = racine projet)
 *
 * Le {@code prefix} (sous-dossier optionnel) permet de charger des thèmes
 * alternatifs : {@code new SpriteLoader("jacquier_mode")} cherche dans
 * {@code sprites/output/jacquier_mode/}.
 */
public class SpriteLoader {

    private final String prefix;   // ex. "" ou "jacquier_mode/"
    private final Map<String, Image> cache = new HashMap<>();

    /** Constructeur par défaut : sprites/output/ */
    public SpriteLoader() {
        this("");
    }

    /**
     * @param subfolder sous-dossier relatif à sprites/output/ (vide = racine)
     */
    public SpriteLoader(String subfolder) {
        this.prefix = subfolder.isEmpty() ? "" : subfolder + "/";
    }

    /** Chargement par chemin relatif au dossier de base du loader. Package-protected. */
    Image load(String relative) {
        String key = prefix + relative;
        if (cache.containsKey(key)) return cache.get(key);

        // 1. Classpath (build Maven)
        var url = getClass().getResource("/sprites/output/" + key);
        if (url != null) {
            Image img = new Image(url.toExternalForm());
            cache.put(key, img);
            return img;
        }

        // 2. Filesystem — workdir = client/
        File f = new File("../sprites/output/" + key);
        if (f.exists()) {
            Image img = new Image(f.toURI().toString());
            cache.put(key, img);
            return img;
        }

        // 3. Filesystem — workdir = racine projet
        f = new File("sprites/output/" + key);
        if (f.exists()) {
            Image img = new Image(f.toURI().toString());
            cache.put(key, img);
            return img;
        }

        System.err.println("[SpriteLoader] Sprite introuvable : " + key);
        cache.put(key, null);
        return null;
    }

    // --- Personnages ---

    public Image getCharacterWalking(int charId, Direction dir, int frame) {
        String code = switch (dir) {
            case UP    -> "N";
            case DOWN  -> "S";
            case LEFT  -> "W";
            case RIGHT -> "E";
        };
        return load("characters/" + charId + "/" + code + "_" + frame + ".png");
    }

    public Image getCharacterDeath(int charId, int frame) {
        return load("characters/" + charId + "/D_" + frame + ".png");
    }

    public Image getCharacterIdle(int charId) {
        return load("characters/" + charId + "/R_0.png");
    }

    // --- Bombes : B2_0 … B2_27 (28 frames) ---

    public Image getBomb(int frame) {
        return load("bomb/B2_" + frame + ".png");
    }

    // --- HUD vie ---

    public Image getHeartFull()  { return load("life/heart_full.png"); }
    public Image getHeartEmpty() { return load("life/heart_empty.png"); }

    // --- Écran victoire ---

    public Image getWinImage() { return load("win.gif"); }

    // --- Explosions : explosion_{variant}_{frame} ---

    private static final int[] EXPLOSION_MAX_FRAME = {13, 13, 13, 13, 13, 13, 13, 12};

    public Image getExplosion(int variant, int frame) {
        int maxFrame = EXPLOSION_MAX_FRAME[variant % EXPLOSION_MAX_FRAME.length];
        return load("explosions/explosion_" + variant + "_" + Math.min(frame, maxFrame) + ".png");
    }

    // --- Sol ---

    public Image getGround(int variant) {
        return load("ground/ground_05.png");
    }

    // --- Murs : block_01 … block_08 ---

    public Image getWall(int variant) {
        return load(String.format("walls/block_%02d.png", variant));
    }
}
