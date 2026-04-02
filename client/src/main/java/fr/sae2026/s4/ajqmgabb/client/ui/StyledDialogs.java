package fr.sae2026.s4.ajqmgabb.client.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Window;

import java.util.Optional;

/**
 * A collection of static utility methods for displaying JavaFX dialogs that adhere
 * to the application's global CSS theme.
 * <p>
 * By default, standard JavaFX dialogs (Alerts, Inputs) use the system's native look,
 * which often clashes with dark-themed game interfaces. This class ensures visual
 * consistency by:
 * <ul>
 * <li>Manually injecting the {@code styles.css} stylesheet into every dialog pane.</li>
 * <li>Removing default system icons ({@code setGraphic(null)}) for a cleaner aesthetic.</li>
 * <li>Enforcing <b>Window Ownership</b>, ensuring dialogs stay centered and on top
 * of the main game window (preventing them from being lost behind other applications).</li>
 * </ul>
 */
public class StyledDialogs {

    /**
     * Private constructor to prevent instantiation of this utility class.
     */
    private StyledDialogs() {}

    /**
     * Opens a styled text input dialog to request information from the user (e.g., a nickname).
     * <p>
     * <b>Pedagogical Note - The Optional Pattern:</b> This method returns an {@link Optional}.
     * If the user types a value and clicks "OK", the Optional contains the string.
     * If the user clicks "Cancel" or closes the window, the Optional is empty.
     * This forces the calling code to explicitly handle the "no-input" case, reducing NullPointerExceptions.
     *
     * @param owner        The parent window (Stage) that should "own" this dialog.
     * @param prompt       The label text displayed next to the input field.
     * @param defaultValue The initial text pre-filled in the field.
     * @return An Optional containing the user's input, or empty if cancelled.
     */
    public static Optional<String> askInput(Window owner, String prompt, String defaultValue) {
        TextInputDialog dlg = new TextInputDialog(defaultValue);

        // Link to parent window for z-order and centering
        dlg.initOwner(owner);
        dlg.setTitle("Bomberman");
        dlg.setHeaderText(null); // Keep it simple without a large header area
        dlg.setGraphic(null);    // Remove the default question mark icon
        dlg.setContentText(prompt);

        applyStyle(dlg.getDialogPane());

        return dlg.showAndWait();
    }

    /**
     * Displays a styled error alert to inform the user of a critical problem (e.g., connection failure).
     *
     * @param owner   The parent window.
     * @param title   The text shown in the window's title bar.
     * @param header  The primary error message (usually displayed in bold).
     * @param detail  Optional technical details or secondary instructions (can be {@code null}).
     */
    public static void showError(Window owner, String title, String header, String detail) {
        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setGraphic(null); // Remove the default red 'X' icon for theme consistency

        if (detail != null) {
            alert.setContentText(detail);
        }

        applyStyle(alert.getDialogPane());

        alert.showAndWait();
    }

    /**
     * Internal helper method that locates the application's global CSS file
     * and attaches it to the provided DialogPane.
     *
     * @param pane The internal container of the JavaFX dialog.
     */
    private static void applyStyle(DialogPane pane) {
        var css = StyledDialogs.class.getResource("/styles.css");
        if (css != null) {
            pane.getStylesheets().add(css.toExternalForm());
        }
    }
}