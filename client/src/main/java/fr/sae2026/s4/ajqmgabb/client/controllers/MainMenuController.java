package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.common.network.ConnectMessage;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Screen;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

public class MainMenuController {

    private static final String DEFAULT_ADDRESS  = "localhost:5555";
    private static final int    LOGICAL_GAME_W   = 610;
    private static final int    LOGICAL_GAME_H   = 730;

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
                // GStreamer ou codec MP4 indisponible — fond vidéo désactivé silencieusement
                System.err.println("[Video] Lecture impossible (GStreamer/codec manquant) : " + e.getMessage());
                return;
            }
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

    /**
     * Affiche les dialogs pseudo + adresse, tente la connexion TCP.
     * Ne navigue vers LobbyList que si la connexion réussit.
     * Toute annulation ou erreur laisse l'utilisateur sur le MainMenu.
     */
    @FXML
    private void goToOnlineLobbyList() {
        // --- Dialog 1 : pseudo ---
        TextInputDialog pseudoDialog = new TextInputDialog(System.getProperty("user.name", "Joueur"));
        pseudoDialog.initOwner(App.getMainStage());
        pseudoDialog.setTitle("Connexion au serveur");
        pseudoDialog.setHeaderText(null);
        pseudoDialog.setContentText("Votre pseudo :");

        Optional<String> pseudoResult = pseudoDialog.showAndWait();
        if (pseudoResult.isEmpty() || pseudoResult.get().isBlank()) return;
        String pseudo = pseudoResult.get().trim();

        // --- Dialog 2 : adresse serveur ---
        TextInputDialog addrDialog = new TextInputDialog(DEFAULT_ADDRESS);
        addrDialog.initOwner(App.getMainStage());
        addrDialog.setTitle("Connexion au serveur");
        addrDialog.setHeaderText(null);
        addrDialog.setContentText("Adresse du serveur (host:port) :");

        Optional<String> addrResult = addrDialog.showAndWait();
        if (addrResult.isEmpty() || addrResult.get().isBlank()) return;

        String[] parts = addrResult.get().trim().split(":", 2);
        String host;
        int    port;
        try {
            host = parts[0].isBlank() ? "localhost" : parts[0];
            port = parts.length > 1 ? Integer.parseInt(parts[1]) : 5555;
        } catch (NumberFormatException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.initOwner(App.getMainStage());
            alert.setTitle("Adresse invalide");
            alert.setHeaderText("Format attendu : host:port  (ex: localhost:5555)");
            alert.showAndWait();
            return;
        }

        final String finalHost = host;
        final int    finalPort = port;

        Thread t = new Thread(() -> {
            try {
                NetworkManager.getInstance().connect(finalHost, finalPort);

                // Connexion réussie — naviguer d'abord (enregistre l'observateur),
                // puis envoyer ConnectMessage pour recevoir LobbyListMessage proprement.
                Platform.runLater(() -> {
                    try {
                        App.setRoot("LobbyList");
                        NetworkManager.getInstance().send(new ConnectMessage(pseudo));
                    } catch (IOException e) {
                        Logger.getInstance().error("Navigation LobbyList impossible : " + e.getMessage());
                    }
                });
            } catch (IOException e) {
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.initOwner(App.getMainStage());
                    alert.setTitle("Erreur de connexion");
                    alert.setHeaderText("Impossible de joindre le serveur");
                    alert.setContentText(finalHost + ":" + finalPort + "\n" + e.getMessage());
                    alert.showAndWait();
                });
            }
        }, "connect-thread");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    private void goToKeyBindings() throws IOException {
        App.setRoot("KeyBindings");
    }
}
