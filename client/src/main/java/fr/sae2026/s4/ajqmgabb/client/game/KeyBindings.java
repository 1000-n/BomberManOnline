package fr.sae2026.s4.ajqmgabb.client.game;

import javafx.scene.input.KeyCode;

/**
 * Singleton centralisant les bindings clavier du joueur.
 *
 * Utilisé par {@link InputHandler} à chaque poll — toute modification
 * ici est prise en compte immédiatement sans redémarrage.
 */
public class KeyBindings {

    private static KeyBindings instance;

    private KeyCode up    = KeyCode.UP;
    private KeyCode down  = KeyCode.DOWN;
    private KeyCode left  = KeyCode.LEFT;
    private KeyCode right = KeyCode.RIGHT;
    private KeyCode bomb  = KeyCode.SPACE;
    private KeyCode chat  = KeyCode.T;

    private KeyBindings() {}

    public static KeyBindings getInstance() {
        if (instance == null) instance = new KeyBindings();
        return instance;
    }

    // -----------------------------------------------------------------------
    // Getters / setters
    // -----------------------------------------------------------------------

    public KeyCode getUp()    { return up; }
    public KeyCode getDown()  { return down; }
    public KeyCode getLeft()  { return left; }
    public KeyCode getRight() { return right; }
    public KeyCode getBomb()  { return bomb; }
    public KeyCode getChat()  { return chat; }

    public void setUp(KeyCode k)    { this.up    = k; }
    public void setDown(KeyCode k)  { this.down  = k; }
    public void setLeft(KeyCode k)  { this.left  = k; }
    public void setRight(KeyCode k) { this.right = k; }
    public void setBomb(KeyCode k)  { this.bomb  = k; }
    public void setChat(KeyCode k)  { this.chat  = k; }

    public void resetToDefaults() {
        up    = KeyCode.UP;
        down  = KeyCode.DOWN;
        left  = KeyCode.LEFT;
        right = KeyCode.RIGHT;
        bomb  = KeyCode.SPACE;
        chat  = KeyCode.T;
    }
}
