package fr.sae2026.s4.ajqmgabb.client.ui;

import fr.sae2026.s4.ajqmgabb.client.game.KeyBindings;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.common.network.ChatMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import java.util.function.Consumer;

/**
 * Barre de chat intégrée dans le layout (entre le canvas et l'AudioBar).
 *
 * Comportement :
 *  - {@link KeyBindings#getChat()} : ouvre le champ de saisie
 *  - ENTRÉE   : envoie le message
 *  - ÉCHAP    : ferme le champ sans envoyer
 *  - Les touches de jeu sont bloquées pendant la saisie
 *
 * Les messages disparaissent automatiquement après {@value MSG_LIFETIME_S}s.
 */
public class ChatOverlay extends VBox implements NetworkObserver {

    private static final int    MAX_MESSAGES = 6;
    private static final double MSG_WIDTH    = 400;

    private final VBox      messagesBox = new VBox(2);
    private final TextField inputField  = new TextField();
    private final Label     hint        = new Label();
    private final HBox      inputRow    = new HBox(6);
    private boolean         active      = false;

    private final Consumer<String>       onSend;
    private final EventHandler<KeyEvent> keyFilter = this::handleKeyEvent;

    public ChatOverlay(Consumer<String> onSend) {
        this.onSend = onSend;

        // Style de la barre — identique à l'AudioBar
        setStyle("-fx-background-color: #1a1a2e;" +
                 "-fx-border-color: #1e1e40 transparent transparent transparent;" +
                 "-fx-border-width: 1 0 0 0;");
        setPadding(new Insets(5, 12, 5, 12));
        setSpacing(2);

        // Messages
        messagesBox.setMaxWidth(MSG_WIDTH);

        // Hint
        refreshHint();
        hint.setTextFill(Color.color(1, 1, 1, 0.45));
        hint.setStyle("-fx-font-size: 10px; -fx-font-style: italic; -fx-font-family: Monospaced;");

        // Champ de saisie
        inputField.setPromptText("Votre message…");
        inputField.setStyle(
                "-fx-background-color: #0f0f26;" +
                "-fx-text-fill: white;" +
                "-fx-prompt-text-fill: #38386a;" +
                "-fx-border-color: #5050cc;" +
                "-fx-border-width: 1;" +
                "-fx-border-radius: 4;" +
                "-fx-background-radius: 4;");
        inputField.setOnAction(e -> sendMessage());
        HBox.setHgrow(inputField, Priority.ALWAYS);

        Label sendHint = new Label("↵ envoyer · Échap annuler");
        sendHint.setTextFill(Color.color(1, 1, 1, 0.35));
        sendHint.setStyle("-fx-font-size: 9px; -fx-font-style: italic;");
        sendHint.setAlignment(Pos.CENTER_RIGHT);

        inputRow.setAlignment(Pos.CENTER_LEFT);
        inputRow.getChildren().addAll(inputField, sendHint);
        inputRow.setVisible(false);
        inputRow.setManaged(false);

        getChildren().addAll(messagesBox, hint, inputRow);
    }

    // -----------------------------------------------------------------------
    // Attacher / détacher
    // -----------------------------------------------------------------------

    public void attachToScene(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
    }

    public void detachFromScene(Scene scene) {
        scene.removeEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
    }

    // -----------------------------------------------------------------------
    // Gestion des touches
    // -----------------------------------------------------------------------

    private void handleKeyEvent(KeyEvent e) {
        KeyCode code = e.getCode();
        if (!active) {
            if (code == KeyBindings.getInstance().getChat()) {
                activate();
                e.consume();
            }
        } else {
            KeyBindings kb = KeyBindings.getInstance();
            if (code == KeyCode.ESCAPE) {
                deactivate();
                e.consume();
            } else if (code == KeyCode.ENTER) {
                sendMessage();
                e.consume();
            } else if (code == kb.getUp()    || code == kb.getDown()  ||
                       code == kb.getLeft()  || code == kb.getRight() ||
                       code == kb.getBomb()) {
                e.consume();
            }
        }
    }

    // -----------------------------------------------------------------------
    // État actif / inactif
    // -----------------------------------------------------------------------

    private void activate() {
        active = true;
        hint.setVisible(false);
        hint.setManaged(false);
        inputRow.setVisible(true);
        inputRow.setManaged(true);
        inputField.requestFocus();
    }

    private void deactivate() {
        active = false;
        inputField.clear();
        inputRow.setVisible(false);
        inputRow.setManaged(false);
        if (messagesBox.getChildren().isEmpty()) {
            hint.setVisible(true);
            hint.setManaged(true);
        }
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) onSend.accept(text);
        inputField.clear();
        deactivate();
    }

    // -----------------------------------------------------------------------
    // NetworkObserver
    // -----------------------------------------------------------------------

    @Override
    public void onMessage(Message message) {
        if (message instanceof ChatMessage msg) {
            addMessage(msg.getSenderPseudo(), msg.getContent());
        }
    }

    // -----------------------------------------------------------------------
    // Ajout d'un message avec disparition automatique
    // -----------------------------------------------------------------------

    private void addMessage(String pseudo, String content) {
        Label lbl = new Label("[" + pseudo + "] " + content);
        lbl.setTextFill(Color.WHITE);
        lbl.setWrapText(true);
        lbl.setMaxWidth(MSG_WIDTH);
        lbl.setStyle("-fx-font-family: Monospaced; -fx-font-size: 11px;");

        messagesBox.getChildren().add(lbl);
        if (messagesBox.getChildren().size() > MAX_MESSAGES) {
            messagesBox.getChildren().remove(0);
        }

        hint.setVisible(false);
        hint.setManaged(false);
    }

    public boolean isActive() { return active; }

    public void refreshHint() {
        hint.setText(KeyBindings.getInstance().getChat().getName() + " : ouvrir le chat");
    }
}
