package fr.sae2026.s4.ajqmgabb.client.model;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Explosion;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.List;

/**
 * Client-side decorator (implemented via inheritance) for the {@link Bomb} entity.
 * <p>
 * This class strictly separates game logic from presentation. It inherits all the
 * physical rules (fuse timers, blast radius calculations) from the parent {@code Bomb} class,
 * but attaches purely visual metadata needed by the {@link fr.sae2026.s4.ajqmgabb.client.render.GameRenderer}.
 * <ul>
 * <li><b>Explosion Variant:</b> Links the color of the resulting explosion to the character ID of the player who placed it.</li>
 * <li><b>Animation Sync:</b> Calculates the precise sprite frame based on the remaining fuse time.</li>
 * </ul>
 */
public class BombView extends Bomb {

    /** The total number of animation frames available for a ticking bomb (e.g., sprites B2_0 through B2_27). */
    private static final int BOMB_FRAMES = 28;

    /**
     * Only top-down explosion variants are used — side-view sheets (1,2,3,4,5,7) are excluded.
     * Index into this array with {@code (raw % length)} to get a safe variant number.
     */
    private static final int[] SAFE_VARIANTS = {0, 6};

    /** An integer representing the color/theme variant of the explosion, derived from the owner's character ID. */
    private final int explosionVariant;

    /**
     * Constructs a new visual representation of a bomb.
     *
     * @param x                The X grid coordinate.
     * @param y                The Y grid coordinate.
     * @param owner            The player entity who dropped this bomb.
     * @param range            The blast radius of the bomb.
     * @param nowMs            The exact timestamp (in milliseconds) when the bomb was placed.
     * @param explosionVariant The character ID of the owner. It is modulo'd by 8 to ensure
     * it maps safely to one of the 8 available sprite color palettes.
     */
    public BombView(int x, int y, Player owner, int range, long nowMs, int explosionVariant) {
        super(x, y, owner, range, nowMs);
        this.explosionVariant = SAFE_VARIANTS[Math.abs(explosionVariant) % SAFE_VARIANTS.length];
    }

    /**
     * Ticks the bomb's internal timer and determines if it should explode.
     * <p>
     * <b>Pedagogical Note - Covariant Return Type:</b> Because {@code ExplosionView} extends
     * {@code Explosion}, Java allows us to change the return type in the overridden method.
     * We delegate the complex physics calculation to {@code super.update()}, and if it explodes,
     * we wrap the physical {@code Explosion} into an {@code ExplosionView} carrying our color variant.
     * This prevents the client renderer from having to perform dangerous downcasts.
     *
     * @param nowMs   The current system timestamp in milliseconds.
     * @param maze    The current layout of the map (for destroying walls).
     * @param players The list of players (for applying damage).
     * @return An {@link ExplosionView} if the fuse expired this tick, or {@code null} if it's still ticking.
     */
    @Override
    public ExplosionView update(long nowMs, Maze maze, List<Player> players) {
        Explosion exp = super.update(nowMs, maze, players);
        if (exp == null) return null;
        return new ExplosionView(exp, explosionVariant);
    }

    /**
     * Forces the bomb to detonate prematurely (e.g., when hit by another explosion).
     * Like {@link #update}, this utilizes a covariant return type to ensure the client
     * receives a strictly visual object back.
     *
     * @param nowMs   The current system timestamp in milliseconds.
     * @param maze    The current layout of the map.
     * @param players The list of players on the map.
     * @return The resulting {@link ExplosionView}.
     */
    @Override
    public ExplosionView triggerChain(long nowMs, Maze maze, List<Player> players) {
        Explosion exp = super.triggerChain(nowMs, maze, players);
        if (exp == null) return null;
        return new ExplosionView(exp, explosionVariant);
    }

    /**
     * Calculates which sprite frame should be drawn based on the bomb's fuse progression.
     * This performs a linear interpolation: an elapsed time of 0 yields frame 0 (fresh bomb),
     * while an elapsed time approaching the fuse duration yields the maximum frame index (about to explode).
     *
     * @param nowMs The current system timestamp in milliseconds.
     * @return An integer representing the animation frame index (0 to 27).
     */
    public int getCurrentFrame(long nowMs) {
        long elapsed = Math.min(nowMs - getPlacedAt(), getFuseDurationMs() - 1);
        double ratio = (double) elapsed / getFuseDurationMs();
        return (int) (ratio * BOMB_FRAMES);
    }

    /**
     * @return The integer identifier determining the color palette of this bomb's explosion.
     */
    public int getExplosionVariant() {
        return explosionVariant;
    }
}