package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.game.KeyBindings;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.io.IOException;

/**
 * Controller responsible for the key bindings configuration screen.
 * This class implements a state-based listener to remap game controls.
 * When a user clicks a binding button, the controller enters a "listening" state.
 * The very next key pressed by the user (except ESCAPE) is captured and assigned
 * as the new binding for that specific action. Pressing ESCAPE aborts the capture
 * process without altering the existing binding.
 */
public class KeyBindingsController {

    @FXML private Button btnUp;
    @FXML private Button btnDown;
    @FXML private Button btnLeft;
    @FXML private Button btnRight;
    @FXML private Button btnBomb;
    @FXML private Button btnChat;

    /** * Keeps track of the button currently waiting for a key press.
     * If null, the controller is in its idle state.
     */
    private Button listeningBtn;

    /** The specific game action associated with the button currently in listening mode. */
    private Action listeningAction;

    /** Internal enumeration to easily map UI buttons to their logical game actions. */
    private enum Action { UP, DOWN, LEFT, RIGHT, BOMB, CHAT }

    /**
     * Initializes the JavaFX controller.
     * This method is automatically invoked after the FXML is loaded. It immediately
     * refreshes the button labels to reflect the current configuration stored in
     * the {@link KeyBindings} singleton.
     * Note: Global key capturing is handled by the root node of the FXML via the
     * {@code onKeyPressed} event, not directly on the buttons.
     */
    @FXML
    public void initialize() {
        refreshLabels();
    }

    // -----------------------------------------------------------------------
    // Keyboard Capture
    // -----------------------------------------------------------------------

    /**
     * Global key press handler attached to the root VBox in the FXML.
     * This method intercepts user keystrokes. If the controller is currently in
     * "listening" mode, it captures the pressed key, updates the binding registry,
     * and stops the event from propagating further using {@code event.consume()}.
     *
     * @param event The keyboard event dispatched by JavaFX.
     */
    @FXML
    private void onKeyPressed(KeyEvent event) {
        if (listeningBtn == null) return;

        KeyCode key = event.getCode();

        if (key == KeyCode.ESCAPE) {
            cancelListening();
            event.consume();
            return;
        }

        KeyBindings kb = KeyBindings.getInstance();
        switch (listeningAction) {
            case UP    -> kb.setUp(key);
            case DOWN  -> kb.setDown(key);
            case LEFT  -> kb.setLeft(key);
            case RIGHT -> kb.setRight(key);
            case BOMB  -> kb.setBomb(key);
            case CHAT  -> kb.setChat(key);
        }

        stopListening();
        refreshLabels();
        event.consume();
    }

    @FXML private void startListenUp()    { startListening(btnUp,    Action.UP);    }
    @FXML private void startListenDown()  { startListening(btnDown,  Action.DOWN);  }
    @FXML private void startListenLeft()  { startListening(btnLeft,  Action.LEFT);  }
    @FXML private void startListenRight() { startListening(btnRight, Action.RIGHT); }
    @FXML private void startListenBomb()  { startListening(btnBomb,  Action.BOMB);  }
    @FXML private void startListenChat()  { startListening(btnChat,  Action.CHAT);  }

    /**
     * Resets all key bindings to their hardcoded default values.
     * It also cancels any active listening state and immediately refreshes
     * the UI to show the default keys.
     */
    @FXML
    private void resetDefaults() {
        KeyBindings.getInstance().resetToDefaults();
        cancelListening();
        refreshLabels();
    }

    /**
     * Navigates the user back to the main menu.
     * Safely cancels any pending key capture before transitioning the scene.
     *
     * @throws IOException If the FXML file for the Main Menu cannot be loaded.
     */
    @FXML
    private void goBack() throws IOException {
        cancelListening();
        App.setRoot("MainMenu");
    }

    /**
     * Initiates the key capture process for a specific button and action.
     * It changes the button's appearance to indicate it is waiting for input
     * and shifts the application focus to the parent layout so that the global
     * {@code onKeyPressed} handler can successfully intercept the next keystroke.
     *
     * @param btn    The UI button that was clicked.
     * @param action The logical game action to be remapped.
     */
    private void startListening(Button btn, Action action) {
        if (listeningBtn == btn) {
            cancelListening();
            return;
        }

        if (listeningBtn != null) cancelListening();

        listeningBtn    = btn;
        listeningAction = action;
        btn.setText("Appuyez sur une touche…");
        btn.setStyle("-fx-background-color: #f0c040; -fx-text-fill: #333;");

        btn.getParent().requestFocus();
    }

    /**
     * Silently clears the listening state and resets the highlighted button's styling.
     */
    private void stopListening() {
        if (listeningBtn != null) listeningBtn.setStyle("");
        listeningBtn    = null;
        listeningAction = null;
    }

    /**
     * Actively cancels the listening state and forces the UI labels to revert
     * to their actual stored values, effectively discarding any pending changes.
     */
    private void cancelListening() {
        stopListening();
        refreshLabels();
    }

    /**
     * Synchronizes the text of all UI buttons with the current configuration
     * stored in the {@link KeyBindings} singleton. It uses {@link #keyName(KeyCode)}
     * to ensure the displayed text is user-friendly.
     */
    private void refreshLabels() {
        KeyBindings kb = KeyBindings.getInstance();
        btnUp.setText(keyName(kb.getUp()));
        btnDown.setText(keyName(kb.getDown()));
        btnLeft.setText(keyName(kb.getLeft()));
        btnRight.setText(keyName(kb.getRight()));
        btnBomb.setText(keyName(kb.getBomb()));
        btnChat.setText(keyName(kb.getChat()));

        for (Button b : new Button[]{btnUp, btnDown, btnLeft, btnRight, btnBomb, btnChat}) {
            b.setStyle("");
        }
    }

    /**
     * Converts a JavaFX {@link KeyCode} into a human-readable, localized string.
     * This provides a much cleaner interface (e.g., displaying arrows instead of "UP").
     *
     * @param code The KeyCode to translate.
     * @return A user-friendly string representation of the key.
     */
    private static String keyName(KeyCode code) {
        return switch (code) {
            case SPACE  -> "Espace";
            case UP     -> "↑";
            case DOWN   -> "↓";
            case LEFT   -> "←";
            case RIGHT  -> "→";
            case ENTER  -> "Entrée";
            case SHIFT  -> "Shift";
            case CONTROL -> "Ctrl";
            case ALT    -> "Alt";
            default     -> code.getName();
        };
    }
}