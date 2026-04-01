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
 *  1. Classpath /sprites/output/... (après mvn compile, resource configurée dans pom.xml)
 *  2. Filesystem ../sprites/output/... (run depuis l'IDE, workdir = module client/)
 *  3. Filesystem sprites/output/...   (workdir = racine projet)
 *
 * Si aucun chemin ne trouve le fichier, une RuntimeException est levée.
 * Les images réussies sont mises en cache pour ne pas recharger à chaque frame.
 */
public class SpriteLoader {

    private static final String CP_BASE = "/sprites/output/";

    private final Map<String, Image> cache = new HashMap<>();

    private Image load(String relative) {
        if (cache.containsKey(relative)) return cache.get(relative);

        // 1. Classpath (build Maven)
        var url = getClass().getResource(CP_BASE + relative);
        if (url != null) {
            Image img = new Image(url.toExternalForm());
            cache.put(relative, img);
            return img;
        }

        // 2. Filesystem — workdir = client/
        File f = new File("../sprites/output/" + relative);
        if (f.exists()) {
            Image img = new Image(f.toURI().toString());
            cache.put(relative, img);
            return img;
        }

        // 3. Filesystem — workdir = racine projet
        f = new File("sprites/output/" + relative);
        if (f.exists()) {
            Image img = new Image(f.toURI().toString());
            cache.put(relative, img);
            return img;
        }

        // Sprite manquant : on met null en cache pour ne pas retenter à chaque frame
        System.err.println("[SpriteLoader] Sprite introuvable : " + relative);
        cache.put(relative, null);
        return null;
    }

    // --- Personnages ---
    // Nommage : {N|D|W|E}_{0|1|2}.png  +  R_0.png (idle)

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

    // --- Explosions : explosion_{variant}_{frame}, 8 variants × 14 frames ---
    // Frames disponibles par variante : 0-13 pour les variantes 0-6, 0-12 pour la variante 7.

    private static final int[] EXPLOSION_MAX_FRAME = {13, 13, 13, 13, 13, 13, 13, 12};

    public Image getExplosion(int variant, int frame) {
        int maxFrame = EXPLOSION_MAX_FRAME[variant % EXPLOSION_MAX_FRAME.length];
        return load("explosions/explosion_" + variant + "_" + Math.min(frame, maxFrame) + ".png");
    }

    // --- Sol : ground_01 … ground_06 ---

    public Image getGround(int variant) {
        return load("ground/ground_05.png");
    }

    // --- Murs : block_01 … block_08 ---

    public Image getWall(int variant) {
        return load(String.format("walls/block_%02d.png", variant));
    }
}
