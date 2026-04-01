package fr.sae2026.s4.ajqmgabb.client.game;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.HashSet;
import java.util.Set;

/**
 * Patron Commande : encapsule la lecture des touches et les cooldowns
 * de répétition pour le déplacement et la pose de bombe.
 *
 * Attacher/détacher proprement via {@link #attach(Scene)} / {@link #detach(Scene)}.
 */
public class InputHandler {

    private static final long MOVE_COOLDOWN_NS       = 150_000_000L; // 150 ms
    private static final long MOVE_COOLDOWN_BOOST_NS =  75_000_000L; //  75 ms (speed boost)
    private static final long BOMB_COOLDOWN_NS       = 300_000_000L; // 300 ms

    private boolean speedMode = false;

    private final Set<KeyCode> pressed = new HashSet<>();
    private long lastMoveNs = 0;
    private long lastBombNs = 0;

    private final EventHandler<KeyEvent> pressHandler   = e -> pressed.add(e.getCode());
    private final EventHandler<KeyEvent> releaseHandler = e -> pressed.remove(e.getCode());

    // -----------------------------------------------------------------------
    // Cycle de vie
    // -----------------------------------------------------------------------

    public void attach(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED,  pressHandler);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, releaseHandler);
    }

    public void detach(Scene scene) {
        scene.removeEventFilter(KeyEvent.KEY_PRESSED,  pressHandler);
        scene.removeEventFilter(KeyEvent.KEY_RELEASED, releaseHandler);
        pressed.clear();
    }

    // -----------------------------------------------------------------------
    // Polling
    // -----------------------------------------------------------------------

    /**
     * Retourne la direction active si le cooldown de déplacement est écoulé,
     * null sinon. Consomme le cooldown à chaque direction retournée.
     */
    /** Active ou désactive la vitesse rapide (boost). */
    public void setSpeedMode(boolean fast) { this.speedMode = fast; }

    public Direction pollMove(long now) {
        long cooldown = speedMode ? MOVE_COOLDOWN_BOOST_NS : MOVE_COOLDOWN_NS;
        if (now - lastMoveNs <= cooldown) return null;
        KeyBindings kb = KeyBindings.getInstance();
        Direction dir = null;
        if      (pressed.contains(kb.getUp()))    dir = Direction.UP;
        else if (pressed.contains(kb.getDown()))  dir = Direction.DOWN;
        else if (pressed.contains(kb.getLeft()))  dir = Direction.LEFT;
        else if (pressed.contains(kb.getRight())) dir = Direction.RIGHT;
        if (dir != null) lastMoveNs = now;
        return dir;
    }

    /**
     * Retourne true si la touche bombe est pressée et le cooldown est écoulé.
     * Consomme le cooldown.
     */
    public boolean pollBomb(long now) {
        if (pressed.contains(KeyBindings.getInstance().getBomb()) && now - lastBombNs > BOMB_COOLDOWN_NS) {
            lastBombNs = now;
            return true;
        }
        return false;
    }

    public void reset() {
        pressed.clear();
        lastMoveNs = 0;
        lastBombNs = 0;
    }
}
