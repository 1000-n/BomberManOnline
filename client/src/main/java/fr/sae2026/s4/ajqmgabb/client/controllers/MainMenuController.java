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

/**
 * Controller for the main menu of the game.
 * This class serves as the primary navigation hub, allowing the user to route to
 * offline configurations, settings (key bindings), or initiate an online multiplayer session.
 * It also handles the background video rendering for the main menu's aesthetic.
 */
public class MainMenuController {

    private static final String DEFAULT_ADDRESS = "localhost:5555";
    private static final int    MENU_W          = 610;
    private static final int    MENU_H          = 730;

    @FXML private MediaView videoView;

    /**
     * Initializes the Main Menu controller.
     * This method is automatically called by JavaFX after the FXML is loaded.
     * It binds the video player utility to the defined {@link MediaView} component,
     * ensuring the background video plays seamlessly at the specified menu dimensions.
     */
    @FXML
    public void initialize() {
        MenuVideoPlayer.attach(videoView, MENU_W, MENU_H);
    }

    /**
     * Navigates the user to the offline game configuration menu.
     * * @throws IOException If the FXML file for the OfflineConfig scene cannot be loaded.
     */
    @FXML
    private void goToOfflineConfig() throws IOException {
        App.setRoot("OfflineConfig");
    }

    /**
     * Navigates the user to the key bindings settings menu.
     * * @throws IOException If the FXML file for the KeyBindings scene cannot be loaded.
     */
    @FXML
    private void goToKeyBindings() throws IOException {
        App.setRoot("KeyBindings");
    }

    /**
     * Orchestrates the online connection process.
     * This method performs several critical steps:
     * 1. Prompts the user for a username (defaulting to the OS session name).
     * 2. Prompts for the server's IP address and port.
     * 3. Parses and validates the input format (host:port).
     * 4. Spawns a background daemon thread to attempt the TCP connection. This prevents
     * the JavaFX UI from freezing while waiting for a network timeout.
     * 5. If successful, it safely transitions to the LobbyList scene using {@code Platform.runLater},
     * and ONLY THEN sends the {@link ConnectMessage}. This exact order guarantees the
     * LobbyListController is fully loaded and registered as a network observer before
     * the server replies with the initial lobby list.
     * * If the user cancels a prompt or the connection fails, appropriate error dialogs are
     * shown and the user remains safely on the Main Menu.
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