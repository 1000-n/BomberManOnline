package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.stage.Screen;
import javafx.util.Duration;

public class MainMenuController {

    private static final int LOGICAL_GAME_W = 610;
    private static final int LOGICAL_GAME_H = 730;

    @FXML private MediaView videoView;

    /** Singleton — GStreamer échoue aléatoirement si on recrée le player à chaque visite. */
    private static MediaPlayer sharedPlayer;
    private static Path        tempVideo;

    private static String getVideoUri() {
        if (tempVideo != null && Files.exists(tempVideo)) return tempVideo.toUri().toString();
        try (InputStream in = MainMenuController.class.getResourceAsStream("/video/menu.mp4")) {
            if (in == null) return null;
            tempVideo = Files.createTempFile("bomberman_menu_", ".mp4");
            tempVideo.toFile().deleteOnExit();
            Files.copy(in, tempVideo, StandardCopyOption.REPLACE_EXISTING);
            return tempVideo.toUri().toString();
        } catch (IOException e) {
            return null;
        }
    }

    @FXML
    public void initialize() {
        if (sharedPlayer == null) {
            String uri = getVideoUri();
            if (uri == null) return;
            MediaPlayer p = new MediaPlayer(new Media(uri));
            p.setMute(true);
            p.setCycleCount(MediaPlayer.INDEFINITE);
            p.setOnError(() -> {
                System.err.println("[Video] Erreur, nouvelle tentative dans 500ms : " + p.getError());
                sharedPlayer = null;
                PauseTransition retry = new PauseTransition(Duration.millis(500));
                retry.setOnFinished(e -> Platform.runLater(this::initialize));
                retry.play();
            });
            p.statusProperty().addListener((obs, old, s) -> {
                if (s == MediaPlayer.Status.READY) p.play();
            });
            sharedPlayer = p;
        }
        if (sharedPlayer == null) return;

        double dpi = Screen.getPrimary().getOutputScaleX();
        videoView.setViewport(new Rectangle2D(0, 0,
            (int) Math.round(LOGICAL_GAME_W * dpi),
            (int) Math.round(LOGICAL_GAME_H * dpi)));
        videoView.setMediaPlayer(sharedPlayer);

        // Reprendre si on revient au menu (état PAUSED ou STOPPED)
        MediaPlayer.Status s = sharedPlayer.getStatus();
        if (s == MediaPlayer.Status.PAUSED || s == MediaPlayer.Status.STOPPED
                || s == MediaPlayer.Status.READY) {
            sharedPlayer.play();
        }

        // Mettre en pause quand on quitte le menu (sans détruire le player)
        videoView.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) sharedPlayer.pause();
        });
    }

    @FXML
    private void goToOfflineConfig() throws IOException {
        App.setRoot("OfflineConfig");
    }

    @FXML
    private void goToOnlineLobbyList() throws IOException {
        App.setRoot("LobbyList");
    }
}
