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
 * Utility class responsible for managing the background video loop in the main menu.
 * <p>
 * This class uses a <b>Static Singleton</b> pattern to manage the {@link MediaPlayer}.
 * Reusing a single player instance is a critical design choice: it prevents memory leaks
 * and GStreamer crashes that often occur when repeatedly creating and destroying high-level
 * media objects during menu navigation.
 * <p>
 * <b>Usage:</b> Simply call {@link #attach(MediaView, int, int)} within your controller's
 * {@code initialize()} method to bind the global video stream to a specific UI view.
 */
public class MenuVideoPlayer {

    /** The unique global player instance. Shared across different visits to the Main Menu. */
    private static MediaPlayer sharedPlayer;

    /** The path to the temporary video file extracted from the application resources. */
    private static Path        tempVideo;

    /** Private constructor to prevent instantiation. */
    private MenuVideoPlayer() {}

    /**
     * Binds the global video player to a specific {@link MediaView} and starts playback.
     * <p>
     * <b>Pedagogical Note - DPI Scaling:</b> JavaFX uses logical units for layout,
     * but video viewports often require pixel-perfect coordinates. This method calculates
     * the current Screen's DPI (Dots Per Inch) scale to ensure the background video
     * is correctly cropped and rendered regardless of the user's monitor resolution (4K, Retina, etc.).
     *
     * @param view     The FXML MediaView component to display the video.
     * @param logicalW The intended logical width of the video viewport in pixels.
     * @param logicalH The intended logical height of the video viewport in pixels.
     */
    public static void attach(MediaView view, int logicalW, int logicalH) {
        // Initialize the player only once
        if (sharedPlayer == null) {
            String uri = getVideoUri();
            if (uri == null) return; // Exit if the video file is missing or unreadable

            try {
                MediaPlayer p = new MediaPlayer(new Media(uri));
                p.setMute(true); // Ensure menu video doesn't interrupt game music
                p.setCycleCount(MediaPlayer.INDEFINITE); // Loop forever

                p.setOnError(() -> {
                    System.err.println("[Video] Erreur lecteur : " + p.getError());
                    sharedPlayer = null;
                });

                // Start playback as soon as the media buffer is ready
                p.statusProperty().addListener((obs, old, s) -> {
                    if (s == MediaPlayer.Status.READY) p.play();
                });

                sharedPlayer = p;
            } catch (Exception e) {
                /* * Silent Failure Strategy:
                 * Video decoding depends on external OS codecs (GStreamer). If they are
                 * missing or incompatible, we fail silently. The background video is
                 * purely aesthetic; the game remains fully playable without it.
                 */
                return;
            }
        }

        // Calculate the physical viewport based on High-DPI screen scaling
        double dpi = Screen.getPrimary().getOutputScaleX();
        view.setViewport(new Rectangle2D(0, 0,
                (int) Math.round(logicalW * dpi),
                (int) Math.round(logicalH * dpi)));

        view.setMediaPlayer(sharedPlayer);

        // Resume playback if the player was previously paused
        MediaPlayer.Status s = sharedPlayer.getStatus();
        if (s == MediaPlayer.Status.PAUSED || s == MediaPlayer.Status.STOPPED
                || s == MediaPlayer.Status.READY) {
            sharedPlayer.play();
        }

        /* * Lifecycle Management:
         * Automatically pause the video whenever the MediaView is removed from the scene
         * (i.e., when the user moves from the Menu to the Game). This saves CPU/GPU
         * resources during active gameplay.
         */
        view.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && sharedPlayer != null) {
                sharedPlayer.pause();
            }
        });
    }

    /**
     * Resolves the URI for the menu video file.
     * <p>
     * <b>Pedagogical Note - Resource Extraction:</b>
     * JavaFX's Media engine often struggles to play files directly from inside a compressed
     * .JAR file. To solve this, we extract the video from our resources into a
     * temporary file on the user's filesystem, then play it from that local URI.
     * The file is marked with {@code deleteOnExit()} to clean up when the game closes.
     *
     * @return A string URI pointing to the usable video file, or null if extraction fails.
     */
    private static String getVideoUri() {
        // Return the existing URI if we have already extracted the video
        if (tempVideo != null && Files.exists(tempVideo)) {
            return tempVideo.toUri().toString();
        }

        try (InputStream in = MenuVideoPlayer.class.getResourceAsStream("/video/menu.mp4")) {
            if (in == null) return null;

            // Create a unique temporary file
            tempVideo = Files.createTempFile("bomberman_menu_", ".mp4");
            tempVideo.toFile().deleteOnExit();

            // Perform the bit-by-bit copy from JAR to Temp storage
            Files.copy(in, tempVideo, StandardCopyOption.REPLACE_EXISTING);

            return tempVideo.toUri().toString();
        } catch (IOException e) {
            System.err.println("[Video] Extraction failed: " + e.getMessage());
            return null;
        }
    }
}