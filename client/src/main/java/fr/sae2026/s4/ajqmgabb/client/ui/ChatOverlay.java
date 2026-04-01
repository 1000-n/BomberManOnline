package fr.sae2026.s4.ajqmgabb.client.ui;

import fr.sae2026.s4.ajqmgabb.client.game.KeyBindings;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.common.network.ChatMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.util.function.Consumer;

/**
 * Overlay de chat en jeu — affiché en superposition sur le canvas.
 *
 * - T         : ouvre le champ de saisie
 * - ENTRÉE    : envoie le message (si champ ouvert et non vide)
 * - ÉCHAP     : ferme le champ sans envoyer
 * - Touches jeu (WASD/flèches/bombe) consommées pendant la saisie
 *   pour ne pas déplacer le joueur en tapant.
 *
 * Implémente {@link NetworkObserver} pour recevoir les ChatMessage du serveur.
 * À enregistrer/désenregistrer via NetworkManager comme tout autre observateur.
 */
public class ChatOverlay extends VBox implements NetworkObserver {

    private static final int    MAX_MESSAGES = 8;
    private static final double PANEL_WIDTH  = 300;

    private final VBox      messagesBox = new VBox(3);
    private final TextField inputField  = new TextField();
    private final Label     hint        = new Label("T : ouvrir le chat");
    private boolean         active      = false;

    private final Consumer<String>       onSend;
    private final EventHandler<KeyEvent> keyFilter = this::handleKeyEvent;

    public ChatOverlay(Consumer<String> onSend) {
        this.onSend = onSend;

        // Fond semi-transparent (Background ne propage pas l'opacité aux enfants)
        setBackground(new Background(new BackgroundFill(
                Color.color(0, 0, 0, 0.55),
                new CornerRadii(6),
                Insets.EMPTY)));
        setPadding(new Insets(6, 8, 6, 8));
        setMaxWidth(PANEL_WIDTH);
        setSpacing(4);

        // Zone messages
        messagesBox.setMaxWidth(PANEL_WIDTH);

        // Hint permanent (masqué dès qu'il y a des messages)
        hint.setTextFill(Color.color(1, 1, 1, 0.45));
        hint.setStyle("-fx-font-size: 10px; -fx-font-style: italic;");

        // Champ de saisie (masqué par défaut)
        inputField.setPromptText("Votre message…");
        inputField.setMaxWidth(PANEL_WIDTH);
        inputField.setVisible(false);
        inputField.setManaged(false);
        inputField.setStyle(
                "-fx-background-color: #1a1a3e;" +
                "-fx-text-fill: white;" +
                "-fx-prompt-text-fill: #666699;" +
                "-fx-border-color: #4444aa;" +
                "-fx-border-width: 1;");
        inputField.setOnAction(e -> sendMessage());

        getChildren().addAll(messagesBox, hint, inputField);

        // Toujours visible : le hint "ENTRÉE" guide le joueur même sans messages
        setVisible(true);
    }

    // -----------------------------------------------------------------------
    // Attacher / détacher (à appeler avant input.attach pour avoir la priorité)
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
            if (code == KeyCode.T) {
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
                // Bloquer les touches jeu pendant la saisie
                e.consume();
            }
        }
    }

    // -----------------------------------------------------------------------
    // État actif / inactif
    // -----------------------------------------------------------------------

    private void activate() {
        active = true;
        setVisible(true);
        setBackground(new Background(new BackgroundFill(
                Color.color(0, 0, 0, 0.75),
                new CornerRadii(6),
                Insets.EMPTY)));
        inputField.setVisible(true);
        inputField.setManaged(true);
        hint.setVisible(false);
        hint.setManaged(false);
        inputField.requestFocus();
    }

    private void deactivate() {
        active = false;
        inputField.clear();
        inputField.setVisible(false);
        inputField.setManaged(false);
        setBackground(new Background(new BackgroundFill(
                Color.color(0, 0, 0, 0.55),
                new CornerRadii(6),
                Insets.EMPTY)));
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
    // NetworkObserver — appelé sur le thread JavaFX
    // -----------------------------------------------------------------------

    @Override
    public void onMessage(Message message) {
        if (message instanceof ChatMessage msg) {
            addMessage(msg.getSenderPseudo(), msg.getContent());
        }
    }

    // -----------------------------------------------------------------------
    // Ajout d'un message
    // -----------------------------------------------------------------------

    private void addMessage(String pseudo, String content) {
        Label lbl = new Label("[" + pseudo + "] " + content);
        lbl.setTextFill(Color.WHITE);
        lbl.setWrapText(true);
        lbl.setMaxWidth(PANEL_WIDTH - 16);
        lbl.setStyle("-fx-font-family: 'Monospaced'; -fx-font-size: 11px;");

        messagesBox.getChildren().add(lbl);
        if (messagesBox.getChildren().size() > MAX_MESSAGES) {
            messagesBox.getChildren().remove(0);
        }

        hint.setVisible(false);
        hint.setManaged(false);
        setVisible(true);
    }

    public boolean isActive() { return active; }
}
