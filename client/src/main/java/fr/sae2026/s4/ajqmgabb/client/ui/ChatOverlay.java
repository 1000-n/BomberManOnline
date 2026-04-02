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
 * An integrated Chat Overlay component that sits between the Game Canvas and the Audio Bar.
 * <p>
 * This class serves dual purposes:
 * <ul>
 * <li><b>UI Component:</b> Manages the display of incoming messages and the input field for sending them.</li>
 * <li><b>Network Observer:</b> Listens for {@link ChatMessage} objects from the server to update the display in real-time.</li>
 * </ul>
 * <p>
 * <b>Pedagogical Note - Event Filtering:</b> This component uses a high-priority {@code EventFilter}.
 * When the chat is "Active," it intercepts directional and action keys (Up, Down, Bomb, etc.)
 * and <i>consumes</i> them. This prevents the {@link fr.sae2026.s4.ajqmgabb.client.game.InputHandler}
 * from seeing those keys, effectively "freezing" the player's movement while they type.
 */
public class ChatOverlay extends VBox implements NetworkObserver {

    private static final int    MAX_MESSAGES = 6;
    private static final double MSG_WIDTH    = 400;

    private final VBox      messagesBox = new VBox(2);
    private final TextField inputField  = new TextField();
    private final Label     hint        = new Label();
    private final HBox      inputRow    = new HBox(6);

    /** Indicates if the user is currently typing in the chat field. */
    private boolean         active      = false;

    /** Callback executed when a message is submitted by the user. */
    private final Consumer<String>       onSend;
    private final EventHandler<KeyEvent> keyFilter = this::handleKeyEvent;

    /**
     * Constructs the chat overlay and defines its visual styling.
     * * @param onSend A lambda or method reference handling the logic of sending the message
     * (usually dispatching it to the {@code NetworkManager}).
     */
    public ChatOverlay(Consumer<String> onSend) {
        this.onSend = onSend;

        // Visual styling — dark futuristic theme consistent with the rest of the HUD
        setStyle("-fx-background-color: #1a1a2e;" +
                "-fx-border-color: #1e1e40 transparent transparent transparent;" +
                "-fx-border-width: 1 0 0 0;");
        setPadding(new Insets(5, 12, 5, 12));
        setSpacing(2);

        // Container for scrolling messages
        messagesBox.setMaxWidth(MSG_WIDTH);

        // Help hint (e.g., "T : open chat")
        refreshHint();
        hint.setTextFill(Color.color(1, 1, 1, 0.45));
        hint.setStyle("-fx-font-size: 10px; -fx-font-style: italic; -fx-font-family: Monospaced;");

        // Styled Input Field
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

        // Hide input field by default until activated by key press
        inputRow.setVisible(false);
        inputRow.setManaged(false);

        getChildren().addAll(messagesBox, hint, inputRow);
    }

    // -----------------------------------------------------------------------
    // Lifecycle Management
    // -----------------------------------------------------------------------

    /**
     * Attaches the chat's event filter to the scene.
     * This must be attached <b>before</b> the game's InputHandler to ensure the chat
     * has priority when active.
     */
    public void attachToScene(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
    }

    /** Cleans up listeners to prevent memory leaks and ghost inputs. */
    public void detachFromScene(Scene scene) {
        scene.removeEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
    }

    // -----------------------------------------------------------------------
    // Keyboard Interception Logic
    // -----------------------------------------------------------------------

    /**
     * Master key event handler.
     * If the chat is closed, it listens for the "Open Chat" key (e.g., 'T').
     * If the chat is open, it captures all typing and explicitly blocks gameplay
     * keys from propagating to the player character.
     */
    private void handleKeyEvent(KeyEvent e) {
        KeyCode code = e.getCode();
        KeyBindings kb = KeyBindings.getInstance();

        if (!active) {
            // Check if the user pressed the configured 'Chat' key
            if (code == kb.getChat()) {
                activate();
                e.consume(); // Don't let the letter 'T' appear in the game loop
            }
        } else {
            // If active, handle special control keys for the UI
            if (code == KeyCode.ESCAPE) {
                deactivate();
                e.consume();
            } else if (code == KeyCode.ENTER) {
                sendMessage();
                e.consume();
            } else if (code == kb.getUp()    || code == kb.getDown()  ||
                    code == kb.getLeft()  || code == kb.getRight() ||
                    code == kb.getBomb()) {
                // IMPORTANT: Block the game loop from seeing these keys while typing!
                e.consume();
            }
        }
    }

    // -----------------------------------------------------------------------
    // Activation States
    // -----------------------------------------------------------------------

    /** Opens the input field and focuses the cursor for immediate typing. */
    private void activate() {
        active = true;
        hint.setVisible(false);
        hint.setManaged(false);
        inputRow.setVisible(true);
        inputRow.setManaged(true);
        inputField.requestFocus();
    }

    /** Closes the input field and clears any unsent text. */
    private void deactivate() {
        active = false;
        inputField.clear();
        inputRow.setVisible(false);
        inputRow.setManaged(false);
        // Show the small hint again if there are no messages to look at
        if (messagesBox.getChildren().isEmpty()) {
            hint.setVisible(true);
            hint.setManaged(true);
        }
    }

    /** Submits the text to the provided consumer and deactivates the overlay. */
    private void sendMessage() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            onSend.accept(text);
        }
        inputField.clear();
        deactivate();
    }

    // -----------------------------------------------------------------------
    // NetworkObserver Implementation
    // -----------------------------------------------------------------------

    @Override
    public void onMessage(Message message) {
        // Automatically add new chat messages to the scroll box when received from the server
        if (message instanceof ChatMessage msg) {
            addMessage(msg.getSenderPseudo(), msg.getContent());
        }
    }

    // -----------------------------------------------------------------------
    // UI Management
    // -----------------------------------------------------------------------

    /**
     * Adds a new message label to the stack.
     * To prevent the UI from growing indefinitely, it removes the oldest message
     * once the {@code MAX_MESSAGES} threshold is reached.
     */
    private void addMessage(String pseudo, String content) {
        Label lbl = new Label("[" + pseudo + "] " + content);
        lbl.setTextFill(Color.WHITE);
        lbl.setWrapText(true);
        lbl.setMaxWidth(MSG_WIDTH);
        lbl.setStyle("-fx-font-family: Monospaced; -fx-font-size: 11px;");

        messagesBox.getChildren().add(lbl);

        // Rolling message buffer: FIFO (First In, First Out)
        if (messagesBox.getChildren().size() > MAX_MESSAGES) {
            messagesBox.getChildren().remove(0);
        }

        hint.setVisible(false);
        hint.setManaged(false);
    }

    /** @return true if the chat input is currently open and focused. */
    public boolean isActive() { return active; }

    /** Synchronizes the hint text with the current user-defined KeyBindings. */
    public void refreshHint() {
        hint.setText(KeyBindings.getInstance().getChat().getName() + " : ouvrir le chat");
    }
}