package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

/**
 * Thème « Tour de France — Porcq Mode ».
 *
 * Assets issus de porcq-resources.png découpé en sous-images :
 *   sprites/output/porcq_mode/
 *     cyclists/{jaune|vert|blanc|pois}_{S|N|E0|E1|W0|W1}.png
 *     ground.png          ← asphalte gris avec lignes blanches
 *     wall_solid.png      ← barrière rouge/blanc (mur indestructible)
 *     wall_breakable.png  ← barrière chevrons rouge (mur cassable)
 *     bomb_{0..3}.png     ← tête de M. Porcq : sérieux → hilare (4 frames)
 *     explosion_0.png     ← explosion
 *
 * Mapping des personnages : charId % 4 → maillot
 *   0 = jaune | 1 = vert | 2 = blanc | 3 = pois
 *
 * Animation bombe (28 frames) : frame/7 → expression 0-3 (de grave à riant).
 */
public class PorcqThemePack implements ThemePack {

    private static final String[] JERSEYS = {"jaune", "vert", "blanc", "pois"};

    /** Loader ciblant sprites/output/porcq_mode/ */
    private final SpriteLoader porcq = new SpriteLoader("porcq_mode");
    /** Loader de secours pour les éléments HUD partagés (cœurs, victoire). */
    private final SpriteLoader def   = new SpriteLoader();

    @Override public String id()    { return "porcq"; }
    @Override public String label() { return "Tour de France \uD83D\uDEB4"; }

    private String jersey(int charId) {
        return JERSEYS[Math.abs(charId) % JERSEYS.length];
    }

    // -----------------------------------------------------------------------
    // Décor
    // -----------------------------------------------------------------------

    @Override
    public Image ground(int variant) {
        return def.load("ground/ground_06.png");
    }

    @Override
    public Image wallSolid(boolean border) {
        return porcq.load("wall_solid.png");
    }

    @Override
    public Image wallBreakable() {
        return porcq.load("wall_breakable.png");
    }

    // -----------------------------------------------------------------------
    // Bombe — tête de M. Porcq de plus en plus joyeuse (4 expressions)
    // -----------------------------------------------------------------------

    @Override
    public Image bomb(int frame) {
        int expr = Math.min(frame / 7, 3); // 28 frames → 4 expressions
        return porcq.load("bomb_" + expr + ".png");
    }

    // -----------------------------------------------------------------------
    // Explosion
    // -----------------------------------------------------------------------

    @Override
    public Image explosion(int variant, int frame) {
        return porcq.load("explosion_" + (frame % 2) + ".png");
    }

    // -----------------------------------------------------------------------
    // Personnages — cyclistes
    // -----------------------------------------------------------------------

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

    @Override
    public Image characterDeath(int charId, int frame) {
        return porcq.load("cyclists/" + jersey(charId) + "_S.png");
    }

    @Override
    public Image characterIdle(int charId) {
        return porcq.load("cyclists/" + jersey(charId) + "_S.png");
    }

    // -----------------------------------------------------------------------
    // HUD — partagé avec le thème classique
    // -----------------------------------------------------------------------

    @Override public Image heartFull()  { return def.getHeartFull();  }
    @Override public Image heartEmpty() { return def.getHeartEmpty(); }
    @Override public Image winImage()   { return def.getWinImage();   }
}
