package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.game.KeyBindings;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.io.IOException;

/**
 * Contrôleur de l'écran de configuration des touches.
 *
 * Cliquer sur un bouton de binding le met en mode "écoute" :
 * la prochaine touche pressée (hors ESCAPE) devient le nouveau binding.
 * ESCAPE annule la capture sans modifier le binding courant.
 */
public class KeyBindingsController {

    @FXML private Button btnUp;
    @FXML private Button btnDown;
    @FXML private Button btnLeft;
    @FXML private Button btnRight;
    @FXML private Button btnBomb;
    @FXML private Button btnChat;

    /** Bouton en cours de reconfiguration, null si aucun. */
    private Button listeningBtn;

    /** Action associée au bouton en écoute. */
    private Action listeningAction;

    private enum Action { UP, DOWN, LEFT, RIGHT, BOMB, CHAT }

    @FXML
    public void initialize() {
        refreshLabels();
        // Capture globale des touches sur la scène — attachée après initialisation
        // via setOnKeyPressed sur le nœud racine (voir onKeyPressed ci-dessous)
    }

    // -----------------------------------------------------------------------
    // Capture clavier
    // -----------------------------------------------------------------------

    /**
     * Appelé par onKeyPressed sur le VBox racine du FXML.
     * Intercepte la touche si un binding est en cours de reconfiguration.
     */
    @FXML
    private void onKeyPressed(KeyEvent event) {
        if (listeningBtn == null) return;

        KeyCode key = event.getCode();

        if (key == KeyCode.ESCAPE) {
            // Annulation — restaure le label d'origine
            cancelListening();
            event.consume();
            return;
        }

        // Appliquer le nouveau binding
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

    // -----------------------------------------------------------------------
    // Handlers boutons de binding
    // -----------------------------------------------------------------------

    @FXML private void startListenUp()    { startListening(btnUp,    Action.UP);    }
    @FXML private void startListenDown()  { startListening(btnDown,  Action.DOWN);  }
    @FXML private void startListenLeft()  { startListening(btnLeft,  Action.LEFT);  }
    @FXML private void startListenRight() { startListening(btnRight, Action.RIGHT); }
    @FXML private void startListenBomb()  { startListening(btnBomb,  Action.BOMB);  }
    @FXML private void startListenChat()  { startListening(btnChat,  Action.CHAT);  }

    @FXML
    private void resetDefaults() {
        KeyBindings.getInstance().resetToDefaults();
        cancelListening();
        refreshLabels();
    }

    @FXML
    private void goBack() throws IOException {
        cancelListening();
        App.setRoot("MainMenu");
    }

    // -----------------------------------------------------------------------
    // Logique interne
    // -----------------------------------------------------------------------

    private void startListening(Button btn, Action action) {
        // Si on re-clique sur le bouton déjà en écoute → annulation
        if (listeningBtn == btn) {
            cancelListening();
            return;
        }
        // Annuler l'écoute précédente si nécessaire
        if (listeningBtn != null) cancelListening();

        listeningBtn    = btn;
        listeningAction = action;
        btn.setText("Appuyez sur une touche…");
        btn.setStyle("-fx-background-color: #f0c040; -fx-text-fill: #333;");
        // Donner le focus au nœud racine pour recevoir les events clavier
        btn.getParent().requestFocus();
    }

    private void stopListening() {
        if (listeningBtn != null) listeningBtn.setStyle("");
        listeningBtn    = null;
        listeningAction = null;
    }

    private void cancelListening() {
        stopListening();
        refreshLabels();
    }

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

    /** Retourne un nom lisible pour un KeyCode (ex: SPACE → "Espace"). */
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
