package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.common.network.ConnectMessage;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;

import java.io.IOException;
import java.util.Optional;

public class MainMenuController {

    private static final String DEFAULT_ADDRESS = "localhost:5555";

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
