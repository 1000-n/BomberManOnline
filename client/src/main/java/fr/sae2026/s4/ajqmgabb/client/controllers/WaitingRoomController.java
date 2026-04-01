package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.common.network.ChatMessage;
import fr.sae2026.s4.ajqmgabb.common.network.CountdownMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameInitAckMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameInitMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LeaveLobbyMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.PlayerReadyMessage;
import fr.sae2026.s4.ajqmgabb.common.network.RequestLobbyStateMessage;

import fr.sae2026.s4.ajqmgabb.client.sprite.SpriteLoader;
import fr.sae2026.s4.ajqmgabb.client.sprite.ThemePack;
import fr.sae2026.s4.ajqmgabb.client.sprite.ThemeRegistry;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.io.IOException;

public class WaitingRoomController implements NetworkObserver {

    @FXML private Label    arenaTitle;
    @FXML private Label    countdownLabel;
    @FXML private ListView<String> playerListView;
    @FXML private TextArea chatArea;
    @FXML private TextField chatInput;
    @FXML private Button   readyButton;
    @FXML private ComboBox<ThemePack> themeCombo;

    private final SpriteLoader sprites = new SpriteLoader();
    private boolean isReady = false;
    private static LobbyUpdateMessage initialData;
    public static void setInitialData(LobbyUpdateMessage msg) {
        initialData = msg;
    }

    @FXML
    public void initialize() {
        arenaTitle.setText("Salon d'attente");
        playerListView.getItems().clear();
        chatArea.clear();
        if (countdownLabel != null) countdownLabel.setText("");
        isReady = false;
        readyButton.setStyle("");
        playerListView.setCellFactory(lv -> new ListCell<>() {
            private final ImageView icon  = new ImageView();
            private final Label     label = new Label();
            private final HBox      box   = new HBox(8, icon, label);
            {
                box.setAlignment(Pos.CENTER_LEFT);
                icon.setFitWidth(32);
                icon.setFitHeight(32);
                icon.setPreserveRatio(true);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                icon.setImage(sprites.getCharacterIdle(getIndex()));
                label.setText(item);
                setGraphic(box);
            }
        });
        // Thème graphique
        themeCombo.getItems().addAll(ThemeRegistry.getInstance().all());
        themeCombo.setConverter(new StringConverter<>() {
            @Override public String toString(ThemePack t) { return t == null ? "" : t.label(); }
            @Override public ThemePack fromString(String s) { return null; }
        });
        themeCombo.setValue(ThemeRegistry.getInstance().current());

        NetworkManager.getInstance().addObserver(this);
        if (initialData != null) {
            updateLobbyUI(initialData);
            initialData = null;
        } else {
            // Retour depuis une partie : demande l'état courant au serveur
            NetworkManager.getInstance().send(new RequestLobbyStateMessage());
        }
    }
    private void updateLobbyUI(LobbyUpdateMessage msgInfo) {
        arenaTitle.setText("Arène ID : " + msgInfo.getLobbyId());
        playerListView.getItems().clear();
        String[] pseudos = msgInfo.getPlayerPseudos();
        boolean[] readyFlags = msgInfo.getReadyFlags();
        for (int i = 0; i < pseudos.length; i++) {
            String status = readyFlags[i] ? " ✔ Prêt" : " ⏳ Pas Prêt";
            playerListView.getItems().add(pseudos[i] + status);
        }
    }


    @Override
    public void onMessage(Message message) {
        Platform.runLater(() -> {
            if (message instanceof LobbyUpdateMessage msg) {
                // Un LobbyUpdate peut arriver pendant un countdown annulé → on reset le label
                countdownLabel.setText("");
                readyButton.setDisable(false);
                updateLobbyUI(msg);
            } else if (message instanceof CountdownMessage msg) {
                countdownLabel.setText("Démarrage dans " + msg.getSecondsLeft() + " s...");
                // Le bouton reste actif : le joueur peut encore se déprêter pour annuler
            } else if (message instanceof ChatMessage msg) {
                chatArea.appendText("[" + msg.getSenderPseudo() + "] : " + msg.getContent() + "\n");
            } else if (message instanceof GameInitMessage msg) {
                System.out.println("Tous les joueurs sont prêts, la partie se lance !");
                NetworkManager.getInstance().removeObserver(this);
                NetworkManager.getInstance().send(new GameInitAckMessage());
                if (themeCombo.getValue() != null) {
                    ThemeRegistry.getInstance().select(themeCombo.getValue().id());
                }
                App.launchOnlineGame(msg);
            }
        });
    }

    @FXML
    private void sendMessage() {
        String text = chatInput.getText().trim();
        if (!text.isEmpty()) {
            NetworkManager.getInstance().send(new ChatMessage("", text));
            chatInput.clear();
        }
    }

    @FXML
    private void toggleReady() {
        isReady = !isReady;
        if (isReady) {
            readyButton.setStyle("-fx-background-color: lightgreen;");
        } else {
            readyButton.setStyle("");
        }
        NetworkManager.getInstance().send(new PlayerReadyMessage());
    }

    @FXML
    private void leaveRoom() throws IOException {
        App.setRoot("LobbyList");
        NetworkManager.getInstance().removeObserver(this);
        NetworkManager.getInstance().send(new LeaveLobbyMessage());
    }
}