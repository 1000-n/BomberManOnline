package fr.sae2026.s4.ajqmgabb.client.ui;

import javafx.geometry.Rectangle2D;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Screen;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Gère le lecteur vidéo de fond du menu principal.
 *
 * Le {@link MediaPlayer} est un singleton pour éviter les crashs GStreamer
 * lors des recréations répétées (navigation menu → retour au menu).
 *
 * Utilisation : appeler {@link #attach(MediaView, int, int)} depuis
 * {@code MainMenuController.initialize()}.
 */
public class MenuVideoPlayer {

    private static MediaPlayer sharedPlayer;
    private static Path        tempVideo;

    private MenuVideoPlayer() {}

    /**
     * Attache le player à la MediaView fournie et démarre la lecture.
     * Sans effet si GStreamer ou le codec est absent (échec silencieux).
     *
     * @param view     MediaView du FXML à alimenter
     * @param logicalW largeur logique du viewport (px indépendants du DPI)
     * @param logicalH hauteur logique du viewport
     */
    public static void attach(MediaView view, int logicalW, int logicalH) {
        if (sharedPlayer == null) {
            String uri = getVideoUri();
            if (uri == null) return;
            try {
                MediaPlayer p = new MediaPlayer(new Media(uri));
                p.setMute(true);
                p.setCycleCount(MediaPlayer.INDEFINITE);
                p.setOnError(() -> {
                    System.err.println("[Video] Erreur lecteur : " + p.getError());
                    sharedPlayer = null;
                });
                p.statusProperty().addListener((obs, old, s) -> {
                    if (s == MediaPlayer.Status.READY) p.play();
                });
                sharedPlayer = p;
            } catch (Exception e) {
                // Échec silencieux — GStreamer absent ou incompatible (ex. JavaFX 23 + GStreamer 1.28)
                // La vidéo de fond est purement décorative, le jeu fonctionne normalement sans elle.
                return;
            }
        }

        double dpi = Screen.getPrimary().getOutputScaleX();
        view.setViewport(new Rectangle2D(0, 0,
                (int) Math.round(logicalW * dpi),
                (int) Math.round(logicalH * dpi)));
        view.setMediaPlayer(sharedPlayer);

        MediaPlayer.Status s = sharedPlayer.getStatus();
        if (s == MediaPlayer.Status.PAUSED || s == MediaPlayer.Status.STOPPED
                || s == MediaPlayer.Status.READY) {
            sharedPlayer.play();
        }

        // Mettre en pause quand la MediaView quitte la scène (changement de vue)
        view.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && sharedPlayer != null) sharedPlayer.pause();
        });
    }

    private static String getVideoUri() {
        if (tempVideo != null && Files.exists(tempVideo)) return tempVideo.toUri().toString();
        try (InputStream in = MenuVideoPlayer.class.getResourceAsStream("/video/menu.mp4")) {
            if (in == null) return null;
            tempVideo = Files.createTempFile("bomberman_menu_", ".mp4");
            tempVideo.toFile().deleteOnExit();
            Files.copy(in, tempVideo, StandardCopyOption.REPLACE_EXISTING);
            return tempVideo.toUri().toString();
        } catch (IOException e) {
            return null;
        }
    }
}
