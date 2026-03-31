package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.common.network.ConnectMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage.LobbyEntry;
import fr.sae2026.s4.ajqmgabb.common.network.JoinLobbyMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.MouseEvent;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class LobbyListController implements NetworkObserver {

    private static final String DEFAULT_ADDRESS = "localhost:5555";

    @FXML private ListView<String> lobbyListView;
    private Map<String, String> lobbyIdMap = new HashMap<>();

    @FXML
    public void initialize() {
        NetworkManager.getInstance().addObserver(this);
        lobbyListView.setOnMouseClicked(this::handleLobbySelection);

        if (!NetworkManager.getInstance().isConnected()) {
            connectToServer();
        }
    }

    private void connectToServer() {
        // --- Dialog 1 : pseudo ---
        TextInputDialog pseudoDialog = new TextInputDialog(System.getProperty("user.name", "Joueur"));
        pseudoDialog.setTitle("Connexion au serveur");
        pseudoDialog.setHeaderText(null);
        pseudoDialog.setContentText("Votre pseudo :");

        Optional<String> pseudoResult = pseudoDialog.showAndWait();
        if (pseudoResult.isEmpty() || pseudoResult.get().isBlank()) {
            try { App.setRoot("MainMenu"); } catch (IOException ignored) {}
            return;
        }
        String pseudo = pseudoResult.get().trim();

        // --- Dialog 2 : adresse serveur ---
        TextInputDialog addrDialog = new TextInputDialog(DEFAULT_ADDRESS);
        addrDialog.setTitle("Connexion au serveur");
        addrDialog.setHeaderText(null);
        addrDialog.setContentText("Adresse du serveur (host:port) :");

        Optional<String> addrResult = addrDialog.showAndWait();
        if (addrResult.isEmpty() || addrResult.get().isBlank()) {
            try { App.setRoot("MainMenu"); } catch (IOException ignored) {}
            return;
        }

        String[] parts = addrResult.get().trim().split(":", 2);
        String   host;
        int      port;
        try {
            host = parts[0].isBlank() ? "localhost" : parts[0];
            port = parts.length > 1 ? Integer.parseInt(parts[1]) : 5555;
        } catch (NumberFormatException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Adresse invalide");
            alert.setHeaderText("Format attendu : host:port  (ex: localhost:5555)");
            alert.showAndWait();
            try { App.setRoot("MainMenu"); } catch (IOException ignored) {}
            return;
        }

        final String finalHost = host;
        final int    finalPort = port;

        // Connexion dans un thread background (opération bloquante)
        Thread t = new Thread(() -> {
            try {
                NetworkManager.getInstance().connect(finalHost, finalPort);
                NetworkManager.getInstance().send(new ConnectMessage(pseudo));
            } catch (IOException e) {
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Erreur de connexion");
                    alert.setHeaderText("Impossible de joindre le serveur");
                    alert.setContentText(finalHost + ":" + finalPort + "\n" + e.getMessage());
                    alert.showAndWait();
                    try { App.setRoot("MainMenu"); } catch (IOException ignored) {}
                });
            }
        }, "connect-thread");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void onMessage(Message message) {
        if (message instanceof LobbyListMessage) {
            LobbyListMessage msgSalons = (LobbyListMessage) message;

            Platform.runLater(() -> {
                lobbyListView.getItems().clear();
                lobbyIdMap.clear();

                for (LobbyEntry salon : msgSalons.getLobbies()) {
                    String affichage = String.format("%s \t [EN ATTENTE] \t\t\t\t\t %d / %d",
                            salon.name(), salon.playerCount(), salon.maxPlayers());
                    lobbyListView.getItems().add(affichage);
                    lobbyIdMap.put(affichage, salon.id());
                }
            });
        }
        else if (message instanceof LobbyUpdateMessage) {
            Platform.runLater(() -> {
                try {
                    NetworkManager.getInstance().removeObserver(this);
                    App.setRoot("WaitingRoom");
                } catch (IOException e) {
                    System.err.println("Erreur lors de la redirection vers la Waiting Room.");
                    e.printStackTrace();
                }
            });
        }
    }

    @FXML
    private void refreshLobbies() {
        System.out.println("Rafraîchissement...");
    }

    @FXML
    private void goToCreateLobby() {
        try {
            NetworkManager.getInstance().removeObserver(this);
            App.setRoot("OnlineCreateLobby");
        } catch (IOException e) {
            System.err.println("Erreur lors de l'ouverture de l'écran de création de salon.");
            e.printStackTrace();
        }
    }

    @FXML
    private void goBack() throws IOException {
        NetworkManager.getInstance().removeObserver(this);
        App.setRoot("MainMenu");
    }

    private void handleLobbySelection(MouseEvent event) {
        if (event.getClickCount() == 2) {
            String selected = lobbyListView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                String lobbyId = lobbyIdMap.get(selected);
                if (lobbyId != null) {
                    System.out.println("Demande de connexion au salon ID : " + lobbyId);
                    NetworkManager.getInstance().send(new JoinLobbyMessage(lobbyId, null));
                }
            }
        }
    }
}