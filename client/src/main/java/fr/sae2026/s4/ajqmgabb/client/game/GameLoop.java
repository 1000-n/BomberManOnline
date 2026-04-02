package fr.sae2026.s4.ajqmgabb.client.game;

import javafx.animation.AnimationTimer;

/**
 * Abstract base class defining the core structure of the game loop using the
 * <b>Template Method</b> design pattern.
 * <p>
 * This class establishes a strict, reusable lifecycle for both offline and online game modes:
 * <ol>
 * <li>{@code start()} &rarr; {@code buildScene()} &rarr; {@code setupInput()} &rarr; {@code AnimationTimer.start()}</li>
 * <li>{@code stop()} &rarr; {@code AnimationTimer.stop()} &rarr; {@code cleanup()}</li>
 * </ol>
 * By declaring the skeletal methods ({@code start} and {@code stop}) as {@code final},
 * it prevents subclasses from accidentally breaking the initialization/teardown sequence.
 * Subclasses only need to implement the abstract hooks to provide their specific behaviors.
 */
public abstract class GameLoop {

    /** * The underlying JavaFX engine that calls the update method on every frame
     * (ideally 60 times per second).
     */
    private AnimationTimer timer;

    /** * Shared flag accessible by subclasses to check if the game session has concluded.
     */
    protected boolean gameOver = false;

    /**
     * Kicks off the game loop lifecycle.
     * This method is marked {@code final} to guarantee that the scene is always built
     * and inputs are always configured <i>before</i> the JavaFX {@link AnimationTimer}
     * is instantiated and started.
     */
    public final void start() {
        buildScene();
        setupInput();

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                onTick(now, now / 1_000_000);
            }
        };
        timer.start();
    }

    /**
     * Safely halts the game loop and releases resources.
     * Marked {@code final} to ensure that the JavaFX timer is properly stopped
     * and dereferenced before triggering the subclass-specific cleanup routine.
     * This sequence is crucial for preventing memory leaks when switching scenes.
     */
    public final void stop() {
        if (timer != null) {
            timer.stop();
            timer = null;
            cleanup();
        }
    }

    /**
     * Hook method invoked during startup to initialize the visual components.
     * Subclasses should use this to construct the JavaFX scene graph, add canvases,
     * bind UI elements, and attach the game view to the main application window.
     */
    protected abstract void buildScene();

    /**
     * Hook method invoked during startup to bind user controls.
     * Subclasses should implement this to attach keyboard or mouse event listeners
     * to the scene, mapping player actions to game commands.
     */
    protected abstract void setupInput();

    /**
     * The core rendering and logic update method called on every frame by the JavaFX engine.
     * Subclasses must implement this to clear the canvas, update entity positions,
     * resolve physics/collisions, and draw the current frame.
     *
     * @param now   The timestamp of the current frame given in nanoseconds.
     * @param nowMs The timestamp of the current frame converted to milliseconds for convenience.
     */
    protected abstract void onTick(long now, long nowMs);

    /**
     * Hook method invoked during teardown.
     * Subclasses must implement this to unregister event listeners, clear large collections,
     * stop localized audio clips, and safely detach from network observers.
     */
    protected abstract void cleanup();
}