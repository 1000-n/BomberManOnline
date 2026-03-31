package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.List;

/**
 * Décorateur (héritage) de Player côté client.
 *
 * Ajouts visuels :
 *  - charId        : indice du personnage (0-34) → dossier de sprites
 *  - lastDir       : dernière direction de déplacement → quelle rangée de sprites
 *  - spriteFrame   : frame courant (0-2) dans la rangée de marche
 *  - isWalking()   : vrai si le joueur a bougé lors du tick précédent
 *
 * Surcharges :
 *  - move()       : même signature que Player (pas de conflit d'erasure), ajoute
 *                   le suivi de direction et le flag movedThisTick.
 *  - placeBomb()  : retour covariant BombView (BombView extends Bomb).
 *  - update()     : loge isWalking avant reset, avance le frame si en mouvement.
 *
 * Pourquoi movedThisTick / isWalking distincts ?
 *  move() est appelé AVANT update() dans la même trame AnimationTimer.
 *  Si on réinitialisait le flag dans move() ou en début d'update(), le renderer
 *  verrait toujours false. On capture donc la valeur dans isWalking juste avant
 *  le reset pour que render() (appelé après update()) lise la bonne valeur.
 */
public class PlayerView extends Player {

    private static final long FRAME_DURATION_MS = 100L; // 10 fps d'animation

    private final int charId;
    private Direction lastDir    = Direction.DOWN;
    private int       spriteFrame = 0;
    private boolean   movedThisTick = false;
    private boolean   isWalking    = false;
    private long      lastFrameMs  = 0;

    public PlayerView(int id, int x, int y, int charId) {
        super(id, x, y);
        this.charId = charId;
    }

    // -----------------------------------------------------------------------
    // Surcharges
    // -----------------------------------------------------------------------

    /** Même signature que Player.move() → surcharge normale, pas d'overload. */
    @Override
    public boolean move(Direction dir, Maze maze, List<Bomb> activeBombs) {
        boolean moved = super.move(dir, maze, activeBombs);
        if (moved) {
            lastDir      = dir;
            movedThisTick = true;
        }
        return moved;
    }

    /**
     * Retour covariant BombView : BombView extends Bomb, le contrat parent est respecté.
     * super.placeBomb() décrémente availableBombs ; on reconstruit un BombView
     * avec les mêmes paramètres pour y ajouter le variant de couleur.
     */
    @Override
    public BombView placeBomb(long nowMs) {
        Bomb b = super.placeBomb(nowMs); // décrémente availableBombs
        if (b == null) return null;
        return new BombView(getX(), getY(), this, getBombRange(), nowMs, charId % 8);
    }

    @Override
    public void update(long nowMs) {
        super.update(nowMs); // recharge bombes

        // Capture avant reset : le renderer lit isWalking après update()
        isWalking    = movedThisTick;
        movedThisTick = false;

        if (isWalking && nowMs - lastFrameMs >= FRAME_DURATION_MS) {
            spriteFrame  = (spriteFrame + 1) % 3;
            lastFrameMs  = nowMs;
        }
    }

    // -----------------------------------------------------------------------
    // Accesseurs visuels
    // -----------------------------------------------------------------------

    /** Mise à jour serveur autoritaire (mode en ligne) : position + PV. */
    public void syncFromServer(int x, int y, int hp) {
        setPosition(x, y);
        setHp(hp);
    }

    public int       getCharId()     { return charId; }
    public Direction getLastDir()    { return lastDir; }
    public int       getSpriteFrame() { return spriteFrame; }
    public boolean   isWalking()     { return isWalking; }
}
