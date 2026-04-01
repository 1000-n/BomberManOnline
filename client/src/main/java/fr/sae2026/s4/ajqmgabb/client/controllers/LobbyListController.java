package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.common.network.JoinLobbyMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage.LobbyEntry;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.input.MouseEvent;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Contrôleur de la liste des salons.
 *
 * La connexion TCP et l'envoi du ConnectMessage sont gérés en amont
 * par {@link MainMenuController} — ce contrôleur n'affiche plus de dialogs.
 * Il se contente d'écouter les messages réseau et d'afficher la liste.
 */
public class LobbyListController implements NetworkObserver {

    @FXML private ListView<String> lobbyListView;
    private final Map<String, String> lobbyIdMap = new HashMap<>();

    @FXML
    public void initialize() {
        NetworkManager.getInstance().addObserver(this);
        lobbyListView.setOnMouseClicked(this::handleLobbySelection);
    }

    // -----------------------------------------------------------------------
    // NetworkObserver
    // -----------------------------------------------------------------------

    @Override
    public void onMessage(Message message) {
        if (message instanceof LobbyListMessage msg) {
            Platform.runLater(() -> {
                lobbyListView.getItems().clear();
                lobbyIdMap.clear();
                for (LobbyEntry salon : msg.getLobbies()) {
                    String affichage = String.format("%s   %d / %d",
                            salon.name(), salon.playerCount(), salon.maxPlayers());
                    lobbyListView.getItems().add(affichage);
                    lobbyIdMap.put(affichage, salon.id());
                }
            });
        } else if (message instanceof LobbyUpdateMessage msg) {
            Platform.runLater(() -> {
                try {
                    NetworkManager.getInstance().removeObserver(this);
                    WaitingRoomController.setInitialData(msg);
                    App.setRoot("WaitingRoom");
                } catch (IOException e) {
                    Logger.getInstance().error("Navigation WaitingRoom impossible : " + e.getMessage());
                }
            });
        }
    }

    // -----------------------------------------------------------------------
    // Handlers boutons
    // -----------------------------------------------------------------------

    @FXML
    private void goToCreateLobby() {
        try {
            NetworkManager.getInstance().removeObserver(this);
            App.setRoot("OnlineCreateLobby");
        } catch (IOException e) {
            Logger.getInstance().error("Navigation OnlineCreateLobby impossible : " + e.getMessage());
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
                    NetworkManager.getInstance().send(new JoinLobbyMessage(lobbyId, null));
                }
            }
        }
    }
}
