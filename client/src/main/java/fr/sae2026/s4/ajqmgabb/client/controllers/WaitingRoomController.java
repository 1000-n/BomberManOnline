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

/**
 * Controller for the waiting room interface in the multiplayer mode.
 * This class manages the lobby state, displaying the list of connected players,
 * handling the ready status, managing the chat, and listening for the game start countdown.
 * It acts as a NetworkObserver to react to incoming server messages in real-time.
 */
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

    /**
     * Injects the initial lobby data before the scene is fully loaded.
     * This static method is used as a temporary "mailbox" to pass the first LobbyUpdateMessage
     * from the previous controller (e.g., LobbyListController) to this one. This ensures
     * the UI is immediately populated upon initialization without visual delays.
     *
     * @param msg The initial update message containing the lobby state and player list.
     */
    public static void setInitialData(LobbyUpdateMessage msg) {
        initialData = msg;
    }

    /**
     * Initializes the JavaFX controller.
     * This method is automatically called after the FXML file has been loaded.
     * It sets up the custom cell factory for the player list to display character icons,
     * populates the theme selection combo box, and registers this controller to listen
     * to network events. If initial data is present, it processes it immediately;
     * otherwise, it requests the current state from the server.
     */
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
            NetworkManager.getInstance().send(new RequestLobbyStateMessage());
        }
    }

    /**
     * Updates the user interface with the latest lobby state.
     * It refreshes the lobby ID title and completely rebuilds the player list view
     * to reflect the currently connected players and their respective "ready" status.
     *
     * @param msgInfo The message containing the latest arrays of player pseudos and ready flags.
     */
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

    /**
     * Handles incoming network messages from the server.
     * Because network messages arrive on a background thread, all UI updates inside
     * this method are wrapped in {@code Platform.runLater} to ensure thread safety.
     * This method dispatches actions based on the message type (e.g., updating the lobby,
     * showing the countdown, appending chat messages, or launching the game).
     *
     * @param message The network message received from the server.
     */
    @Override
    public void onMessage(Message message) {
        Platform.runLater(() -> {
            if (message instanceof LobbyUpdateMessage msg) {
                countdownLabel.setText("");
                readyButton.setDisable(false);
                updateLobbyUI(msg);
            } else if (message instanceof CountdownMessage msg) {
                countdownLabel.setText("Démarrage dans " + msg.getSecondsLeft() + " s...");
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

    /**
     * Reads the text from the chat input field and sends it to the server.
     * If the input is empty or contains only whitespace, the action is ignored.
     * The input field is automatically cleared after a successful send.
     */
    @FXML
    private void sendMessage() {
        String text = chatInput.getText().trim();
        if (!text.isEmpty()) {
            NetworkManager.getInstance().send(new ChatMessage("", text));
            chatInput.clear();
        }
    }

    /**
     * Toggles the local player's "ready" state for the game.
     * It visually updates the button's background color to provide immediate feedback,
     * and sends a {@link PlayerReadyMessage} to the server to synchronize the state
     * with other clients.
     */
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

    /**
     * Handles the process of leaving the current waiting room.
     * To prevent network race conditions, it first transitions the scene back to the Lobby List,
     * then unregisters this controller from the network observer list, and finally
     * sends the {@link LeaveLobbyMessage} to notify the server.
     *
     * @throws IOException If the FXML file for the Lobby List scene cannot be loaded.
     */
    @FXML
    private void leaveRoom() throws IOException {
        App.setRoot("LobbyList");
        NetworkManager.getInstance().removeObserver(this);
        NetworkManager.getInstance().send(new LeaveLobbyMessage());
    }
}