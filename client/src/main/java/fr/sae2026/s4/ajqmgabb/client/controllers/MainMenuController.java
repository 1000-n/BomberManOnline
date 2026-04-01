package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;

import java.io.File;
import java.io.IOException;

import javafx.stage.Screen;

public class MainMenuController {

    /** Chemin absolu vers la vidéo de fond enregistrée avec OBS. */
    private static final String VIDEO_PATH = "C:/Users/brice/Videos/2026-04-01 09-58-13.mp4";

    /**
     * Taille logique (CSS px) de la zone jeu : canvas 15×15 à tileSize=40
     * + barre de titre Windows.
     * Le viewport réel est multiplié par le DPI scale pour correspondre aux
     * pixels physiques de la vidéo OBS (ex : 150% DPI → viewport ×1.5).
     */
    private static final int LOGICAL_GAME_W = 610; // +10px pour les bordures de fenêtre
    // canvas 654px (15×40 + 54 HUD) + barre de volume 44px + barre de titre Windows 32px
    private static final int LOGICAL_GAME_H = 730;

    @FXML private MediaView videoView;

    private MediaPlayer mediaPlayer;

    @FXML
    public void initialize() {
        File videoFile = new File(VIDEO_PATH);
        if (!videoFile.exists()) return;

        Media media = new Media(videoFile.toURI().toString());
        mediaPlayer = new MediaPlayer(media);
        mediaPlayer.setMute(true);
        mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
        mediaPlayer.setOnError(() ->
            System.err.println("[Video] Erreur lecture : " + mediaPlayer.getError())
        );

        Runnable startPlayback = () -> {
            double dpi = Screen.getPrimary().getOutputScaleX();
            int vpW = (int) Math.round(LOGICAL_GAME_W * dpi);
            int vpH = (int) Math.round(LOGICAL_GAME_H * dpi);
            videoView.setViewport(new Rectangle2D(0, 0, vpW, vpH));
            mediaPlayer.play();
        };

        // setOnReady ne se déclenche pas si le media est déjà en cache (déjà READY)
        if (mediaPlayer.getStatus() == MediaPlayer.Status.READY) {
            startPlayback.run();
        } else {
            mediaPlayer.setOnReady(startPlayback);
        }

        videoView.setMediaPlayer(mediaPlayer);

        // Arrêt automatique quand le MediaView quitte la scène (navigation vers un autre écran)
        videoView.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) stopVideo();
        });
    }

    private void stopVideo() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
            mediaPlayer = null;
        }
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
