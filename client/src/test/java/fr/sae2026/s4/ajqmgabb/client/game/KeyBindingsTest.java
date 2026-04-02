package fr.sae2026.s4.ajqmgabb.client.game;

import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires de KeyBindings (Singleton).
 * KeyCode est une enum JavaFX accessible sans toolkit.
 */
class KeyBindingsTest {

    @AfterEach
    void resetAfterTest() {
        KeyBindings.getInstance().resetToDefaults();
    }

    // -----------------------------------------------------------------------
    // Singleton
    // -----------------------------------------------------------------------

    @Test
    void getInstanceReturnsSameObject() {
        assertSame(KeyBindings.getInstance(), KeyBindings.getInstance());
    }

    // -----------------------------------------------------------------------
    // Valeurs par défaut
    // -----------------------------------------------------------------------

    @Test
    void defaultBindingsAreCorrect() {
        KeyBindings kb = KeyBindings.getInstance();
        assertEquals(KeyCode.UP,    kb.getUp());
        assertEquals(KeyCode.DOWN,  kb.getDown());
        assertEquals(KeyCode.LEFT,  kb.getLeft());
        assertEquals(KeyCode.RIGHT, kb.getRight());
        assertEquals(KeyCode.SPACE, kb.getBomb());
        assertEquals(KeyCode.T,     kb.getChat());
    }

    // -----------------------------------------------------------------------
    // Setters
    // -----------------------------------------------------------------------

    @Test
    void setUpChangesBinding() {
        KeyBindings.getInstance().setUp(KeyCode.W);
        assertEquals(KeyCode.W, KeyBindings.getInstance().getUp());
    }

    @Test
    void setDownChangesBinding() {
        KeyBindings.getInstance().setDown(KeyCode.S);
        assertEquals(KeyCode.S, KeyBindings.getInstance().getDown());
    }

    @Test
    void setLeftChangesBinding() {
        KeyBindings.getInstance().setLeft(KeyCode.A);
        assertEquals(KeyCode.A, KeyBindings.getInstance().getLeft());
    }

    @Test
    void setRightChangesBinding() {
        KeyBindings.getInstance().setRight(KeyCode.D);
        assertEquals(KeyCode.D, KeyBindings.getInstance().getRight());
    }

    @Test
    void setBombChangesBinding() {
        KeyBindings.getInstance().setBomb(KeyCode.B);
        assertEquals(KeyCode.B, KeyBindings.getInstance().getBomb());
    }

    @Test
    void setChatChangesBinding() {
        KeyBindings.getInstance().setChat(KeyCode.C);
        assertEquals(KeyCode.C, KeyBindings.getInstance().getChat());
    }

    // -----------------------------------------------------------------------
    // resetToDefaults
    // -----------------------------------------------------------------------

    @Test
    void resetToDefaultsRestoresAllBindings() {
        KeyBindings kb = KeyBindings.getInstance();
        kb.setUp(KeyCode.W);
        kb.setDown(KeyCode.S);
        kb.setLeft(KeyCode.A);
        kb.setRight(KeyCode.D);
        kb.setBomb(KeyCode.B);
        kb.setChat(KeyCode.C);

        kb.resetToDefaults();

        assertEquals(KeyCode.UP,    kb.getUp());
        assertEquals(KeyCode.DOWN,  kb.getDown());
        assertEquals(KeyCode.LEFT,  kb.getLeft());
        assertEquals(KeyCode.RIGHT, kb.getRight());
        assertEquals(KeyCode.SPACE, kb.getBomb());
        assertEquals(KeyCode.T,     kb.getChat());
    }
}
