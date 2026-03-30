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

    private static final String DEFAULT_HOST = "localhost";
    private static final int    DEFAULT_PORT = 5555;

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
        TextInputDialog dialog = new TextInputDialog(System.getProperty("user.name", "Joueur"));
        dialog.setTitle("Connexion au serveur");
        dialog.setHeaderText("Serveur : " + DEFAULT_HOST + ":" + DEFAULT_PORT);
        dialog.setContentText("Votre pseudo :");

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty() || result.get().isBlank()) {
            // Annulation → retour au menu
            try { App.setRoot("MainMenu"); } catch (IOException ignored) {}
            return;
        }

        String pseudo = result.get().trim();

        // Connexion dans un thread background (opération bloquante)
        Thread t = new Thread(() -> {
            try {
                NetworkManager.getInstance().connect(DEFAULT_HOST, DEFAULT_PORT);
                NetworkManager.getInstance().send(new ConnectMessage(pseudo));
            } catch (IOException e) {
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Erreur de connexion");
                    alert.setHeaderText("Impossible de joindre le serveur");
                    alert.setContentText(DEFAULT_HOST + ":" + DEFAULT_PORT + "\n" + e.getMessage());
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