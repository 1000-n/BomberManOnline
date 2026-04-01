package fr.sae2026.s4.ajqmgabb.client.sprite;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.scene.image.Image;

/**
 * Thème classique — délègue au {@link SpriteLoader} standard.
 */
public class DefaultThemePack implements ThemePack {

    private final SpriteLoader sprites = new SpriteLoader();

    @Override public String id()    { return "default"; }
    @Override public String label() { return "Classique"; }

    @Override public Image ground(int variant)           { return sprites.getGround(variant); }
    @Override public Image wallSolid(boolean border)     { return sprites.getWall(border ? 4 : 8); }
    @Override public Image wallBreakable()               { return sprites.getWall(3); }
    @Override public Image bomb(int frame)               { return sprites.getBomb(frame); }
    @Override public Image explosion(int variant, int f) { return sprites.getExplosion(variant, f); }

    @Override
    public Image characterWalking(int charId, Direction dir, int frame) {
        return sprites.getCharacterWalking(charId, dir, frame);
    }
    @Override
    public Image characterDeath(int charId, int frame) {
        return sprites.getCharacterDeath(charId, frame);
    }
    @Override public Image characterIdle(int charId) { return sprites.getCharacterIdle(charId); }

    @Override public Image heartFull()  { return sprites.getHeartFull();  }
    @Override public Image heartEmpty() { return sprites.getHeartEmpty(); }
    @Override public Image winImage()   { return sprites.getWinImage();   }
}
