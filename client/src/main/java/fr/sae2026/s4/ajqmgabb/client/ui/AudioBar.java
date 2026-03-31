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
 * Composant UI : barre de contrôle audio (mute + slider volume).
 *
 * Usage : {@code new VBox(canvas, AudioBar.build())}
 */
public final class AudioBar {

    private AudioBar() {}

    public static HBox build() {
        AudioManager audio = AudioManager.getInstance();

        Button muteBtn = new Button("\uD83D\uDD0A"); // 🔊
        muteBtn.setStyle("-fx-font-size: 16; -fx-background-color: #444466; -fx-text-fill: white; -fx-cursor: hand;");
        muteBtn.setOnAction(e -> {
            audio.toggleMute();
            muteBtn.setText(audio.isMuted() ? "\uD83D\uDD07" : "\uD83D\uDD0A"); // 🔇 / 🔊
        });

        Label volLabel = new Label("Volume");
        volLabel.setTextFill(Color.WHITE);
        volLabel.setStyle("-fx-font-family: Monospaced; -fx-font-size: 13;");

        Slider volSlider = new Slider(0, 100, 50);
        volSlider.setPrefWidth(160);
        volSlider.setShowTickMarks(false);
        // Empêcher les flèches du slider de consommer les touches de déplacement
        volSlider.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.LEFT  || e.getCode() == KeyCode.RIGHT ||
                e.getCode() == KeyCode.UP    || e.getCode() == KeyCode.DOWN) {
                e.consume();
            }
        });
        volSlider.setStyle("-fx-control-inner-background: #444466;");
        volSlider.valueProperty().addListener((obs, oldVal, newVal) ->
            audio.setVolume(newVal.doubleValue() / 100.0)
        );

        HBox bar = new HBox(10, muteBtn, volLabel, volSlider);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(6, 12, 6, 12));
        bar.setStyle("-fx-background-color: #1a1a2e;");
        return bar;
    }
}
