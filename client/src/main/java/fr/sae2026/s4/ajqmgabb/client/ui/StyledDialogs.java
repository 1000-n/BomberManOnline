package fr.sae2026.s4.ajqmgabb.client.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Window;

import java.util.Optional;

/**
 * Utilitaires de dialogs JavaFX appliquant le thème CSS de l'application.
 *
 * Tous les dialogs créés ici :
 *  - Reçoivent {@code styles.css} pour rester cohérents avec le thème sombre
 *  - Suppriment l'icône système par défaut ({@code setGraphic(null)})
 *  - Sont liés à la fenêtre parente pour rester au premier plan
 */
public class StyledDialogs {

    private StyledDialogs() {}

    /**
     * Ouvre un champ de saisie styléé.
     *
     * @param owner        fenêtre parente (pour le z-order)
     * @param prompt       texte affiché à gauche du champ
     * @param defaultValue valeur pré-remplie
     * @return la valeur saisie, ou {@link Optional#empty()} si annulé
     */
    public static Optional<String> askInput(Window owner, String prompt, String defaultValue) {
        TextInputDialog dlg = new TextInputDialog(defaultValue);
        dlg.initOwner(owner);
        dlg.setTitle("Bomberman");
        dlg.setHeaderText(null);
        dlg.setGraphic(null);
        dlg.setContentText(prompt);
        applyStyle(dlg.getDialogPane());
        return dlg.showAndWait();
    }

    /**
     * Affiche une alerte d'erreur stylée.
     *
     * @param owner   fenêtre parente
     * @param title   titre de la fenêtre
     * @param header  message principal (gras)
     * @param detail  détail optionnel (peut être {@code null})
     */
    public static void showError(Window owner, String title, String header, String detail) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setGraphic(null);
        if (detail != null) alert.setContentText(detail);
        applyStyle(alert.getDialogPane());
        alert.showAndWait();
    }

    private static void applyStyle(DialogPane pane) {
        var css = StyledDialogs.class.getResource("/styles.css");
        if (css != null) pane.getStylesheets().add(css.toExternalForm());
    }
}
