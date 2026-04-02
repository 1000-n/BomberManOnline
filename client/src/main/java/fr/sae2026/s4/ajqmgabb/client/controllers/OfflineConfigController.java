package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.sprite.ThemePack;
import fr.sae2026.s4.ajqmgabb.client.sprite.ThemeRegistry;
import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.io.IOException;

/**
 * Controller responsible for the offline (local) game configuration interface.
 * This class handles all user inputs required to set up a single-player match against AI.
 * It manages the selection of map dimensions, the number and behavior of AI enemies,
 * the procedural generation algorithm for the maze, and the visual theme of the game.
 */
public class OfflineConfigController {

    @FXML private ComboBox<String> mapSizeCombo;
    @FXML private HBox customSizeBox;
    @FXML private Spinner<Integer> customWidthSpinner;
    @FXML private Spinner<Integer> customHeightSpinner;
    @FXML private Spinner<Integer> enemyCountSpinner;
    @FXML private ComboBox<String> iaTypeCombo;
    @FXML private ComboBox<GenerationAlgorithm> algoCombo;
    @FXML private ComboBox<ThemePack> themeCombo;

    /**
     * Initializes the JavaFX controller after the FXML file is loaded.
     * This method is responsible for setting up the initial state of the UI components:
     * - Populating the map size drop-down and linking it to the visibility of custom spinners.
     * - Defining strict numerical boundaries (min, max, default, step) for the width, height, and enemy spinners.
     * - Configuring custom {@link StringConverter}s for the algorithm and theme combo boxes so that
     * they display human-readable labels in the UI while keeping their underlying technical object types.
     */
    @FXML
    public void initialize() {
        mapSizeCombo.getItems().addAll("Petite (11x11)", "Moyenne (15x15)", "Grande (21x21)", "Personnalisée...");
        mapSizeCombo.getSelectionModel().select(1);
        mapSizeCombo.setOnAction(event -> checkCustomSizeVisibility());

        customWidthSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(5, 51, 15, 2));
        customHeightSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(5, 51, 15, 2));
        checkCustomSizeVisibility();

        enemyCountSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 7, 3));

        iaTypeCombo.getItems().addAll("Aléatoire", "Kamikaze (Agressive)", "Survivant (Défensive)", "Stratège (Équilibrée)");
        iaTypeCombo.getSelectionModel().select(0);

        algoCombo.getItems().addAll(GenerationAlgorithm.values());
        algoCombo.setConverter(new StringConverter<>() {
            @Override public String toString(GenerationAlgorithm a) {
                if (a == null) return "";
                return switch (a) {
                    case DFS                -> "Serpent - Exploration (DFS)";
                    case RANDOM_MERGE       -> "Blocs - Fusion aléatoire (Kruskal)";
                    case PRIM               -> "Étoilé - Frontière (Prim)";
                    case RECURSIVE_DIVISION -> "Salles - Division récursive";
                };
            }
            @Override public GenerationAlgorithm fromString(String s) { return null; }
        });
        algoCombo.setValue(GenerationAlgorithm.DFS);

        themeCombo.getItems().addAll(ThemeRegistry.getInstance().all());
        themeCombo.setConverter(new StringConverter<>() {
            @Override public String toString(ThemePack t) { return t == null ? "" : t.label(); }
            @Override public ThemePack fromString(String s) { return null; }
        });
        themeCombo.setValue(ThemeRegistry.getInstance().current());
    }

    /**
     * Dynamically updates the visibility of the custom dimensions input fields.
     * This method is triggered whenever the user changes the value of the map size combo box.
     * It ensures the width and height spinners are only displayed and calculated in the layout
     * when the "Personnalisée..." (Custom) option is actively selected.
     */
    private void checkCustomSizeVisibility() {
        boolean isCustom = "Personnalisée...".equals(mapSizeCombo.getValue());
        customSizeBox.setVisible(isCustom);
        customSizeBox.setManaged(isCustom);
    }

    /**
     * Gathers all the configuration settings from the interface and launches the local game session.
     * It parses the selected map size by either reading the custom spinners or extracting the
     * dimensions embedded in the predefined option string (e.g., extracting 11 and 11 from "Petite (11x11)").
     * It also registers the selected graphical theme globally before instructing the main {@link App}
     * to start the game engine with the configured parameters.
     */
    @FXML
    private void startLocalGame() {
        int finalWidth, finalHeight;

        if ("Personnalisée...".equals(mapSizeCombo.getValue())) {
            finalWidth  = customWidthSpinner.getValue();
            finalHeight = customHeightSpinner.getValue();
        } else {
            String s = mapSizeCombo.getValue();
            String dims = s.substring(s.indexOf('(') + 1, s.indexOf(')'));
            String[] parts = dims.split("x");
            finalWidth  = Integer.parseInt(parts[0]);
            finalHeight = Integer.parseInt(parts[1]);
        }

        if (themeCombo.getValue() != null) {
            ThemeRegistry.getInstance().select(themeCombo.getValue().id());
        }

        App.launchLocalGame(finalWidth, finalHeight, 1,
                enemyCountSpinner.getValue(), iaTypeCombo.getValue(), algoCombo.getValue());
    }

    /**
     * Cancels the offline configuration process and navigates back to the main menu.
     *
     * @throws IOException If the FXML file corresponding to the MainMenu scene cannot be loaded.
     */
    @FXML
    private void goBack() throws IOException {
        App.setRoot("MainMenu");
    }
}