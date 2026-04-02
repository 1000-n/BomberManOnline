package fr.sae2026.s4.ajqmgabb.client.ui;

import fr.sae2026.s4.ajqmgabb.client.audio.AudioManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;

/**
 * A specialized UI component providing global audio controls (mute and volume slider).
 * <p>
 * This class follows a <b>Static Factory</b> approach. Instead of being instantiated,
 * it provides a static {@link #build()} method that constructs and returns a fully
 * configured JavaFX {@link HBox} containing the audio interface.
 * <p>
 * <b>Usage:</b> Usually placed at the bottom of the game scene:
 * {@code new VBox(gameCanvas, AudioBar.build())}
 */
public final class AudioBar {

    /**
     * Private constructor to prevent instantiation.
     */
    private AudioBar() {}

    /**
     * Constructs and configures the audio control bar.
     * <p>
     * <b>Pedagogical Note - Input Pollution Management:</b>
     * In a game, UI elements like Sliders often "capture" arrow key inputs by default.
     * To prevent a user from accidentally moving their character while adjusting the
     * volume, this method implements a {@code KeyEvent} filter. It intercepts and
     * consumes directional key presses, ensuring they never propagate to the game engine.
     *
     * @return A styled HBox containing the volume slider and mute button.
     */
    public static HBox build() {
        // Access the global Singleton for audio management
        AudioManager audio = AudioManager.getInstance();

        // 1. Mute/Unmute Button
        Button muteBtn = new Button("\uD83D\uDD0A"); // Default: Speaker with waves 🔊
        muteBtn.setStyle("-fx-font-size: 16; -fx-background-color: #444466; -fx-text-fill: white; -fx-cursor: hand;");
        muteBtn.setFocusTraversable(false);
        muteBtn.setOnAction(e -> {
            audio.toggleMute();
            // Update icon based on state: Speaker with cross 🔇 / Speaker with waves 🔊
            muteBtn.setText(audio.isMuted() ? "\uD83D\uDD07" : "\uD83D\uDD0A");
        });

        // 2. Volume Label
        Label volLabel = new Label("Volume");
        volLabel.setTextFill(Color.WHITE);
        volLabel.setStyle("-fx-font-family: Monospaced; -fx-font-size: 13;");

        // 3. Volume Slider (0 to 100 range)
        Slider volSlider = new Slider(0, 100, 50);
        volSlider.setPrefWidth(160);
        volSlider.setShowTickMarks(false);

        /* * CRITICAL: Event Filter.
         * By default, a focused Slider reacts to Arrow Keys. We use addEventFilter
         * to 'consume' these events so the player doesn't move their character
         * while the slider is focused.
         */
        volSlider.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            KeyCode code = e.getCode();
            if (code == KeyCode.LEFT || code == KeyCode.RIGHT ||
                    code == KeyCode.UP   || code == KeyCode.DOWN) {
                e.consume(); // Stops the event from reaching the GameLoop's InputHandler
            }
        });

        volSlider.setStyle("-fx-control-inner-background: #444466;");

        // Listen for changes and update the AudioManager (converts 0-100 to 0.0-1.0)
        volSlider.valueProperty().addListener((obs, oldVal, newVal) ->
                audio.setVolume(newVal.doubleValue() / 100.0)
        );

        // 4. Layout Container
        HBox bar = new HBox(10, muteBtn, volLabel, volSlider);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(6, 12, 6, 12));
        bar.setStyle("-fx-background-color: #1a1a2e;"); // Dark futuristic blue theme

        return bar;
    }
}