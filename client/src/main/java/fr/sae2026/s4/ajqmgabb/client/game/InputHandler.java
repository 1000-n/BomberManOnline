package fr.sae2026.s4.ajqmgabb.client.game;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.HashSet;
import java.util.Set;

/**
 * Controller responsible for capturing and interpreting keyboard inputs.
 * <p>
 * This class acts as a bridge between asynchronous JavaFX UI events and the synchronous
 * game loop. Instead of triggering actions the exact moment a key is pressed, it maintains
 * a live "snapshot" of all currently pressed keys in a {@link Set}. The game engine can then
 * poll this handler on every frame to see what actions should be taken.
 * <p>
 * It also encapsulates strict cooldown timers (in nanoseconds) to prevent players from
 * moving too fast or spamming bombs, acting as a rate limiter.
 */
public class InputHandler {

    // Nanosecond constants for precise timing calculations (1 millisecond = 1,000,000 nanoseconds)
    private static final long MOVE_COOLDOWN_NS       = 150_000_000L; // 150 ms standard move interval
    private static final long MOVE_COOLDOWN_BOOST_NS =  75_000_000L; //  75 ms interval when speed boost is active
    private static final long BOMB_COOLDOWN_NS       = 300_000_000L; // 300 ms interval between bomb placements

    /** Flag indicating if the player currently possesses a speed boost power-up. */
    private boolean speedMode = false;

    /** A dynamic collection of all keys currently being held down by the user. */
    private final Set<KeyCode> pressed = new HashSet<>();

    /** Timestamp (in nanoseconds) of the last registered movement step. */
    private long lastMoveNs = 0;

    /** Timestamp (in nanoseconds) of the last registered bomb placement. */
    private long lastBombNs = 0;

    /** Event listener that adds a key to the active set the moment it is pressed down. */
    private final EventHandler<KeyEvent> pressHandler   = e -> pressed.add(e.getCode());

    /** Event listener that removes a key from the active set the moment it is released. */
    private final EventHandler<KeyEvent> releaseHandler = e -> pressed.remove(e.getCode());

    /**
     * Attaches the input listeners to the specified JavaFX Scene.
     * Uses {@code addEventFilter} instead of {@code addEventHandler} to intercept key events
     * during the capturing phase, guaranteeing that inputs are registered before any other
     * UI component (like a button or text field) can accidentally consume them.
     *
     * @param scene The active game scene to listen to.
     */
    public void attach(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED,  pressHandler);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, releaseHandler);
    }

    /**
     * Detaches the input listeners from the scene and clears the active key state.
     * It is critically important to call this method when the game ends or the scene changes
     * to prevent memory leaks and "ghost" inputs carrying over to the next game session.
     *
     * @param scene The active game scene to detach from.
     */
    public void detach(Scene scene) {
        scene.removeEventFilter(KeyEvent.KEY_PRESSED,  pressHandler);
        scene.removeEventFilter(KeyEvent.KEY_RELEASED, releaseHandler);
        pressed.clear();
    }

    /** * Toggles the rapid-movement state of the input handler.
     * When activated, the movement cooldown is halved, effectively doubling the player's movement speed.
     * * @param fast {@code true} to enable the speed boost cooldown, {@code false} for standard speed.
     */
    public void setSpeedMode(boolean fast) { this.speedMode = fast; }

    /**
     * Evaluates the current state of the keyboard to determine if the player should move.
     * This method first checks if enough time has passed since the last movement (rate limiting).
     * If the cooldown has expired, it checks the pressed keys against the user's custom {@link KeyBindings}.
     *
     * @param now The current system timestamp in nanoseconds.
     * @return The {@link Direction} the player intends to move, or {@code null} if no movement
     * keys are pressed or the cooldown has not yet expired.
     */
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
     * Evaluates whether the player intends to place a bomb and is legally allowed to do so.
     * It prevents the player from dropping multiple bombs instantly by holding down the bomb key.
     *
     * @param now The current system timestamp in nanoseconds.
     * @return {@code true} if the bomb key is currently pressed AND the placement cooldown has expired.
     */
    public boolean pollBomb(long now) {
        if (pressed.contains(KeyBindings.getInstance().getBomb()) && now - lastBombNs > BOMB_COOLDOWN_NS) {
            lastBombNs = now;
            return true;
        }
        return false;
    }

    /**
     * Hard-resets the internal state of the input handler.
     * This forces the system to forget all currently pressed keys and resets all cooldown timers.
     * Useful when the game pauses, when the window loses focus, or upon respawning.
     */
    public void reset() {
        pressed.clear();
        lastMoveNs = 0;
        lastBombNs = 0;
    }
}