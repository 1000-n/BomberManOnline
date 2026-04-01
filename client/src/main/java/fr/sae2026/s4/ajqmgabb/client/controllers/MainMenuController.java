package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.ui.MenuVideoPlayer;
import fr.sae2026.s4.ajqmgabb.client.ui.StyledDialogs;
import fr.sae2026.s4.ajqmgabb.common.network.ConnectMessage;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.media.MediaView;

import java.io.IOException;
import java.util.Optional;

public class MainMenuController {

    private static final String DEFAULT_ADDRESS = "localhost:5555";
    private static final int    MENU_W          = 610;
    private static final int    MENU_H          = 730;

    @FXML private MediaView videoView;

    @FXML
    public void initialize() {
        MenuVideoPlayer.attach(videoView, MENU_W, MENU_H);
    }

    // -----------------------------------------------------------------------
    // Navigation
    // -----------------------------------------------------------------------

    @FXML
    private void goToOfflineConfig() throws IOException {
        App.setRoot("OfflineConfig");
    }

    @FXML
    private void goToKeyBindings() throws IOException {
        App.setRoot("KeyBindings");
    }

    // -----------------------------------------------------------------------
    // Connexion en ligne
    // -----------------------------------------------------------------------

    /**
     * Demande le pseudo et l'adresse serveur, puis tente la connexion TCP.
     * Ne navigue vers LobbyList que si la connexion réussit.
     * Toute annulation ou erreur laisse l'utilisateur sur le MainMenu.
     */
    @FXML
    private void goToOnlineLobbyList() {
        Optional<String> pseudoResult = StyledDialogs.askInput(
                App.getMainStage(), "Votre pseudo :", System.getProperty("user.name", "Joueur"));
        if (pseudoResult.isEmpty() || pseudoResult.get().isBlank()) return;
        String pseudo = pseudoResult.get().trim();

        Optional<String> addrResult = StyledDialogs.askInput(
                App.getMainStage(), "Adresse du serveur (host:port) :", DEFAULT_ADDRESS);
        if (addrResult.isEmpty() || addrResult.get().isBlank()) return;

        String[] parts = addrResult.get().trim().split(":", 2);
        String host;
        int    port;
        try {
            host = parts[0].isBlank() ? "localhost" : parts[0];
            port = parts.length > 1 ? Integer.parseInt(parts[1]) : 5555;
        } catch (NumberFormatException e) {
            StyledDialogs.showError(App.getMainStage(),
                    "Adresse invalide",
                    "Format attendu : host:port  (ex: localhost:5555)",
                    null);
            return;
        }

        final String finalHost = host;
        final int    finalPort = port;

        Thread t = new Thread(() -> {
            try {
                NetworkManager.getInstance().connect(finalHost, finalPort);
                // Naviguer d'abord (enregistre l'observateur LobbyListController),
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
                Platform.runLater(() -> StyledDialogs.showError(
                        App.getMainStage(),
                        "Erreur de connexion",
                        "Impossible de joindre le serveur",
                        finalHost + ":" + finalPort + "\n" + e.getMessage()));
            }
        }, "connect-thread");
        t.setDaemon(true);
        t.start();
    }
}
