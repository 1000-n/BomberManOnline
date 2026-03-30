package fr.sae2026.s4.ajqmgabb.client.controller;

import fr.sae2026.s4.ajqmgabb.client.network.MessageListener;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.common.dto.LobbyInfoDTO;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.GameConfig;
import fr.sae2026.s4.ajqmgabb.common.network.messages.JoinLobbyMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.LobbyUpdateMessage;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Contrôleur de la vue liste des salons (MVC — Controller).
 * S'abonne au {@link NetworkManager} (pattern Observateur) pour recevoir les mises à jour.
 *
 * <p>Vue associée : {@code lobby-list.fxml}</p>
 */
public class LobbyListController implements MessageListener {

    @FXML private TextField pseudoField;
    @FXML private ListView<String> lobbyListView;
    @FXML private Button joinButton;
    @FXML private Label statusLabel;

    private final ObservableList<String> lobbyItems = FXCollections.observableArrayList();
    private java.util.List<LobbyInfoDTO> currentLobbies = new java.util.ArrayList<>();

    @FXML
    public void initialize() {
        lobbyListView.setItems(lobbyItems);
        NetworkManager.getInstance().addListener(this);
    }

    @FXML
    private void onConnect() {
        String host = "localhost"; // TODO: champ de saisie host
        String pseudo = pseudoField.getText().trim();
        if (pseudo.isEmpty()) {
            statusLabel.setText("Entrez un pseudo.");
            return;
        }

        try {
            NetworkManager.getInstance().connect(host, GameConfig.SERVER_PORT);
            statusLabel.setText("Connecté. Choisissez un salon.");
            joinButton.setDisable(false);
        } catch (IOException e) {
            statusLabel.setText("Connexion impossible : " + e.getMessage());
        }
    }

    @FXML
    private void onJoin() {
        int selectedIndex = lobbyListView.getSelectionModel().getSelectedIndex();
        if (selectedIndex < 0 || selectedIndex >= currentLobbies.size()) return;

        LobbyInfoDTO lobby = currentLobbies.get(selectedIndex);
        String pseudo = pseudoField.getText().trim();
        NetworkManager.getInstance().send(new JoinLobbyMessage(lobby.id(), pseudo));
    }

    @Override
    public void onMessage(Message message) {
        if (message == null) {
            Platform.runLater(() -> statusLabel.setText("Déconnecté du serveur."));
            return;
        }
        switch (message.getType()) {
            case LOBBY_LIST -> {
                LobbyListMessage msg = (LobbyListMessage) message;
                Platform.runLater(() -> updateLobbies(msg.lobbies()));
            }
            case LOBBY_UPDATE -> {
                LobbyUpdateMessage msg = (LobbyUpdateMessage) message;
                Platform.runLater(() -> applyLobbyUpdate(msg.lobby()));
            }
            case JOIN_LOBBY -> Platform.runLater(this::navigateToLobbyRoom);
            default -> {}
        }
    }

    private void updateLobbies(java.util.List<LobbyInfoDTO> lobbies) {
        currentLobbies = lobbies;
        lobbyItems.clear();
        for (LobbyInfoDTO l : lobbies) {
            lobbyItems.add(String.format("%s  [%s]  %d/%d", l.name(), l.state(), l.playerCount(), l.maxPlayers()));
        }
    }

    private void applyLobbyUpdate(LobbyInfoDTO updated) {
        for (int i = 0; i < currentLobbies.size(); i++) {
            if (currentLobbies.get(i).id() == updated.id()) {
                currentLobbies.set(i, updated);
                lobbyItems.set(i, String.format("%s  [%s]  %d/%d",
                        updated.name(), updated.state(), updated.playerCount(), updated.maxPlayers()));
                return;
            }
        }
    }

    private void navigateToLobbyRoom() {
        try {
            NetworkManager.getInstance().removeListener(this);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fr/sae2026/s4/ajqmgabb/client/lobby-room.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) lobbyListView.getScene().getWindow();
            stage.setScene(new Scene(root, 800, 600));
        } catch (IOException e) {
            statusLabel.setText("Erreur de navigation : " + e.getMessage());
        }
    }
}
