package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.ChatMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameInitMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LeaveLobbyMessage;
import fr.sae2026.s4.ajqmgabb.common.network.PlayerReadyMessage;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import java.io.IOException;

public class WaitingRoomController implements NetworkObserver {

    @FXML private Label arenaTitle;
    @FXML private ListView<String> playerListView;
    @FXML private TextArea chatArea;
    @FXML private TextField chatInput;
    @FXML private Button readyButton;

    private boolean isReady = false;

    @FXML
    public void initialize() {
        arenaTitle.setText("Salon d'attente");
        playerListView.getItems().clear();
        chatArea.clear();
        NetworkManager.getInstance().addObserver(this);
    }

    @Override
    public void onMessage(Message message) {
        Platform.runLater(() -> {
            if (message instanceof LobbyUpdateMessage) {
                LobbyUpdateMessage msgInfo = (LobbyUpdateMessage) message;
                arenaTitle.setText("Arène ID : " + msgInfo.getLobbyId());
                playerListView.getItems().clear();
                String[] pseudos = msgInfo.getPlayerPseudos();
                boolean[] readyFlags = msgInfo.getReadyFlags();
                for (int i = 0; i < pseudos.length; i++) {
                    String status = readyFlags[i] ? " ✔ Prêt" : " ⏳ Pas Prêt";
                    playerListView.getItems().add(pseudos[i] + status);
                }
            }
            else if (message instanceof ChatMessage) {
                ChatMessage msgChat = (ChatMessage) message;
                chatArea.appendText("[" + msgChat.getSenderPseudo() + "] : " + msgChat.getContent() + "\n");
            }
            else if (message instanceof GameInitMessage) {
                System.out.println("Tous les joueurs sont prêts, la partie se lance !");
                NetworkManager.getInstance().removeObserver(this);
                try {
                    App.setRoot("Game");
                } catch (IOException e) {
                    System.err.println("Erreur lors du chargement de l'arène de jeu : " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });
    }

    @FXML
    private void sendMessage() {
        String messageText = chatInput.getText().trim();
        if (!messageText.isEmpty()) {
            NetworkManager.getInstance().send(new ChatMessage("", messageText));
            chatInput.clear();
        }
    }

    @FXML
    private void toggleReady() {
        isReady = !isReady;
        if (isReady) {
            readyButton.setStyle("-fx-background-color: lightgreen;");
            System.out.println("Statut : Prêt");
        } else {
            readyButton.setStyle("");
            System.out.println("Statut : Pas prêt");
        }
        NetworkManager.getInstance().send(new PlayerReadyMessage());
    }

    @FXML
    private void leaveRoom() throws IOException {
        NetworkManager.getInstance().send(new LeaveLobbyMessage());
        NetworkManager.getInstance().removeObserver(this);
        App.setRoot("LobbyList");
    }
}