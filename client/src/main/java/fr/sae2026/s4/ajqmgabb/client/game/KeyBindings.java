package fr.sae2026.s4.ajqmgabb.client.game;

import javafx.scene.input.KeyCode;

/**
 * A Singleton registry that acts as the single source of truth for the local player's keyboard bindings.
 * <p>
 * By centralizing the control scheme here, any part of the application (such as the settings menu)
 * can easily read or modify the active keys. Because the {@link InputHandler} polls this instance
 * on every frame, any changes made to the bindings will take effect instantly during gameplay,
 * without requiring a restart or a reload of the scene.
 */
public class KeyBindings {

    private static KeyBindings instance;

    // Active key mappings, initialized to their default values
    private KeyCode up    = KeyCode.UP;
    private KeyCode down  = KeyCode.DOWN;
    private KeyCode left  = KeyCode.LEFT;
    private KeyCode right = KeyCode.RIGHT;
    private KeyCode bomb  = KeyCode.SPACE;
    private KeyCode chat  = KeyCode.T;

    /**
     * Private constructor to prevent external instantiation using the 'new' keyword.
     * This strictly enforces the Singleton design pattern, ensuring only one set of
     * bindings exists in memory at any given time.
     */
    private KeyBindings() {}

    /**
     * Retrieves the global instance of the KeyBindings registry.
     * This method implements "lazy initialization": the instance is only created into memory
     * the very first time this method is called, rather than at application startup.
     *
     * @return The unique global instance of the KeyBindings class.
     */
    public static KeyBindings getInstance() {
        if (instance == null) instance = new KeyBindings();
        return instance;
    }

    /* * Standard getters and setters.
     * Modifying these values updates the controls instantly across the entire application.
     */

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

    /**
     * Restores all keyboard controls to their original, hardcoded default values.
     * (Directional arrows for movement, SPACE for placing bombs, and T for opening the chat).
     * This acts as a safe fallback mechanism if the user accidentally creates an unplayable
     * configuration or wishes to reset their preferences.
     */
    public void resetToDefaults() {
        up    = KeyCode.UP;
        down  = KeyCode.DOWN;
        left  = KeyCode.LEFT;
        right = KeyCode.RIGHT;
        bomb  = KeyCode.SPACE;
        chat  = KeyCode.T;
    }
}