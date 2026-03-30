package fr.sae2026.s4.ajqmgabb.client.controller;

import fr.sae2026.s4.ajqmgabb.client.network.MessageListener;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.messages.ChatMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.LobbyCountdownMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.PlayerReadyMessage;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Contrôleur de la salle d'attente d'un salon (MVC — Controller).
 * S'abonne au {@link NetworkManager} (pattern Observateur).
 *
 * <p>Vue associée : {@code lobby-room.fxml}</p>
 */
public class LobbyRoomController implements MessageListener {

    @FXML private Label lobbyNameLabel;
    @FXML private ListView<String> playerListView;
    @FXML private TextArea chatArea;
    @FXML private TextField chatInput;
    @FXML private Button readyButton;
    @FXML private Button quitButton;
    @FXML private Label countdownLabel;

    private boolean isReady = false;
    private int localPlayerId;  // fourni lors du JOIN_LOBBY

    @FXML
    public void initialize() {
        NetworkManager.getInstance().addListener(this);
    }

    @FXML
    private void onReady() {
        isReady = !isReady;
        readyButton.setText(isReady ? "Annuler" : "Prêt");
        NetworkManager.getInstance().send(new PlayerReadyMessage(localPlayerId, isReady));
    }

    @FXML
    private void onQuit() {
        NetworkManager.getInstance().removeListener(this);
        // TODO: envoyer LeaveLobbyMessage et revenir à la liste des salons
    }

    @FXML
    private void onSendChat() {
        String text = chatInput.getText().trim();
        if (text.isEmpty()) return;
        chatInput.clear();
        NetworkManager.getInstance().send(new ChatMessage(localPlayerId, "moi", text, System.currentTimeMillis()));
    }

    @Override
    public void onMessage(Message message) {
        if (message == null) return;
        switch (message.getType()) {
            case CHAT -> {
                ChatMessage msg = (ChatMessage) message;
                Platform.runLater(() ->
                        chatArea.appendText("[" + msg.pseudo() + "] " + msg.content() + "\n"));
            }
            case LOBBY_COUNTDOWN -> {
                LobbyCountdownMessage msg = (LobbyCountdownMessage) message;
                Platform.runLater(() -> countdownLabel.setText("Départ dans " + msg.secondsRemaining() + "s"));
            }
            case GAME_INIT -> Platform.runLater(this::navigateToGame);
            default -> {}
        }
    }

    private void navigateToGame() {
        try {
            NetworkManager.getInstance().removeListener(this);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fr/sae2026/s4/ajqmgabb/client/game.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) chatArea.getScene().getWindow();
            stage.setScene(new Scene(root, 900, 700));
        } catch (IOException e) {
            chatArea.appendText("[ERREUR] Navigation impossible : " + e.getMessage() + "\n");
        }
    }

    public void setLocalPlayerId(int id) { this.localPlayerId = id; }
}
