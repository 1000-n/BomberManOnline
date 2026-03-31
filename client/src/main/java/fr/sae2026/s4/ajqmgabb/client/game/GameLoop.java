package fr.sae2026.s4.ajqmgabb.client.game;

import javafx.animation.AnimationTimer;

/**
 * Template Method : structure commune des boucles de jeu offline et online.
 *
 * Cycle de vie :
 *   start() → buildScene() → setupInput() → AnimationTimer.start()
 *   stop()  → AnimationTimer.stop() → cleanup()
 *
 * Les sous-classes implémentent les étapes abstraites sans toucher
 * à l'enchaînement général.
 */
public abstract class GameLoop {

    private AnimationTimer timer;
    protected boolean gameOver = false;

    // -----------------------------------------------------------------------
    // API publique — final pour garantir l'ordre du cycle de vie
    // -----------------------------------------------------------------------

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

    /** Arrête le timer et libère les ressources. Idempotent. */
    public final void stop() {
        if (timer != null) {
            timer.stop();
            timer = null;
            cleanup();
        }
    }

    // -----------------------------------------------------------------------
    // Étapes du template — à implémenter par les sous-classes
    // -----------------------------------------------------------------------

    /** Construit la scène JavaFX (canvas, layout, audio). */
    protected abstract void buildScene();

    /** Attache les listeners clavier et les observateurs réseau. */
    protected abstract void setupInput();

    /** Appelé ~60×/s par l'AnimationTimer. */
    protected abstract void onTick(long now, long nowMs);

    /** Détache les listeners, libère les ressources (observateurs réseau, etc.). */
    protected abstract void cleanup();
}
