package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

/**
 * Thème « Mode Jacquier » — Peugeot 106, trottoirs, roues, parpin.
 *
 * Assets issus du fichier 106-resources.png découpé en sous-images :
 *   sprites/output/jacquier_mode/
 *     cars/{blue|red|gray|black}_{S|N|E0|E1|W0|W1}.png
 *     ground.png       ← trottoir (aussi utilisé comme bombe = effet troll)
 *     bomb.png         ← trottoir (identique au sol — invisible !)
 *     wall_solid.png   ← parpin (mur indestructible)
 *     wall_breakable.png ← roue (mur destructible)
 *     explosion_0.png / explosion_1.png
 *
 * Mapping des personnages : charId % 4 → couleur
 *   0 = bleu | 1 = rouge | 2 = gris | 3 = noir
 *
 * Animation latérale : frames E0/E1 alternées (left = miroir horizontal déjà généré).
 * Directions N/S : une seule image, pas d'animation de marche.
 * Mort : pas de sprite dédié — la vue de face (S) est conservée.
 */
public class JacquierThemePack implements ThemePack {

    private static final String[] COLORS = {"blue", "red", "gray", "black"};

    /** Loader ciblant sprites/output/jacquier_mode/ */
    private final SpriteLoader jaq = new SpriteLoader("jacquier_mode");
    /** Loader de secours pour les éléments HUD partagés (cœurs, victoire). */
    private final SpriteLoader def = new SpriteLoader();

    @Override public String id()    { return "jacquier"; }
    @Override public String label() { return "Mode Jacquier 106 \uD83D\uDE97"; }

    private String color(int charId) {
        return COLORS[Math.abs(charId) % COLORS.length];
    }

    // -----------------------------------------------------------------------
    // Décor
    // -----------------------------------------------------------------------

    @Override
    public Image ground(int variant) {
        return jaq.load("ground.png");
    }

    @Override
    public Image wallSolid(boolean border) {
        return jaq.load("wall_solid.png");
    }

    @Override
    public Image wallBreakable() {
        return jaq.load("wall_breakable.png");
    }

    // -----------------------------------------------------------------------
    // Bombe = trottoir (camouflé dans le sol → effet troll)
    // -----------------------------------------------------------------------

    @Override
    public Image bomb(int frame) {
        return jaq.load("bomb.png");
    }

    // -----------------------------------------------------------------------
    // Explosion — 2 frames disponibles
    // -----------------------------------------------------------------------

    @Override
    public Image explosion(int variant, int frame) {
        return jaq.load("explosion_" + (frame % 2) + ".png");
    }

    // -----------------------------------------------------------------------
    // Personnages — voitures
    // -----------------------------------------------------------------------

    @Override
    public Image characterWalking(int charId, Direction dir, int frame) {
        String c = color(charId);
        return switch (dir) {
            case UP    -> jaq.load("cars/" + c + "_N.png");
            case DOWN  -> jaq.load("cars/" + c + "_S.png");
            case RIGHT -> jaq.load("cars/" + c + "_E" + (frame % 2) + ".png");
            case LEFT  -> jaq.load("cars/" + c + "_W" + (frame % 2) + ".png");
        };
    }

    @Override
    public Image characterDeath(int charId, int frame) {
        // Pas d'animation de mort : vue de face conservée
        return jaq.load("cars/" + color(charId) + "_S.png");
    }

    @Override
    public Image characterIdle(int charId) {
        return jaq.load("cars/" + color(charId) + "_S.png");
    }

    // -----------------------------------------------------------------------
    // HUD — éléments partagés avec le thème classique
    // -----------------------------------------------------------------------

    @Override public Image heartFull()  { return def.getHeartFull();  }
    @Override public Image heartEmpty() { return def.getHeartEmpty(); }
    @Override public Image winImage()   { return def.getWinImage();   }
}
