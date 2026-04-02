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
 * Controller responsible for displaying the list of available multiplayer lobbies.
 * * Note: The initial TCP connection and the dispatch of the ConnectMessage are handled
 * prior to this scene by the {@link MainMenuController}. This controller focuses
 * strictly on listening to network updates regarding available rooms, rendering them,
 * and allowing the user to either join an existing room or navigate to the creation screen.
 */
public class LobbyListController implements NetworkObserver {

    @FXML private ListView<String> lobbyListView;

    /**
     * A mapping between the display string shown in the UI and the actual hidden Lobby ID.
     * This is necessary because the JavaFX ListView only stores the display text, but the
     * server requires the exact UUID to identify which lobby the user wants to join.
     */
    private final Map<String, String> lobbyIdMap = new HashMap<>();

    /**
     * Initializes the JavaFX controller after the FXML has been loaded.
     * It registers this controller as an active listener for incoming network messages
     * and sets up a mouse event listener to detect when a user double-clicks on a lobby.
     */
    @FXML
    public void initialize() {
        NetworkManager.getInstance().addObserver(this);
        lobbyListView.setOnMouseClicked(this::handleLobbySelection);
    }

    /**
     * Handles incoming network messages from the server.
     * Because network listening happens on a background thread, all UI modifications
     * are strictly wrapped inside {@code Platform.runLater} to ensure JavaFX thread safety.
     * * - {@link LobbyListMessage}: Clears and rebuilds the lobby list and the ID map based on the fresh server data.
     * - {@link LobbyUpdateMessage}: Indicates that the server accepted the join request. It unregisters
     * this controller, passes the initial data to the Waiting Room, and switches the scene.
     *
     * @param message The network message received from the server.
     */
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


    /**
     * Navigates the user to the lobby creation screen.
     * It safely unregisters the network observer to prevent memory leaks or message
     * processing overlaps before changing the active scene.
     */
    @FXML
    private void goToCreateLobby() {
        try {
            NetworkManager.getInstance().removeObserver(this);
            App.setRoot("OnlineCreateLobby");
        } catch (IOException e) {
            Logger.getInstance().error("Navigation OnlineCreateLobby impossible : " + e.getMessage());
        }
    }

    /**
     * Returns the user to the main menu.
     * Disconnects the observer so this controller stops receiving background network updates.
     *
     * @throws IOException If the Main Menu FXML file cannot be loaded.
     */
    @FXML
    private void goBack() throws IOException {
        NetworkManager.getInstance().removeObserver(this);
        App.setRoot("MainMenu");
    }

    /**
     * Handles mouse click events on the lobby list view.
     * If the user double-clicks an item, this method retrieves the display text,
     * uses the {@code lobbyIdMap} to find the corresponding hidden server ID,
     * and dispatches a {@link JoinLobbyMessage} to the server to attempt a connection.
     *
     * @param event The mouse event triggered by clicking on the ListView.
     */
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