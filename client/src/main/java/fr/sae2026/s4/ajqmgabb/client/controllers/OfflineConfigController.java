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

public class OfflineConfigController {

    @FXML private ComboBox<String> mapSizeCombo;
    @FXML private HBox customSizeBox;
    @FXML private Spinner<Integer> customWidthSpinner;
    @FXML private Spinner<Integer> customHeightSpinner;

    @FXML private Spinner<Integer> playerCountSpinner;
    @FXML private Spinner<Integer> enemyCountSpinner;
    @FXML private ComboBox<String> iaTypeCombo;
    @FXML private ComboBox<GenerationAlgorithm> algoCombo;
    @FXML private ComboBox<ThemePack> themeCombo;

    @FXML
    public void initialize() {
        // Taille de la carte
        mapSizeCombo.getItems().addAll("Petite (11x11)", "Moyenne (15x15)", "Grande (21x21)", "Personnalisée...");
        mapSizeCombo.getSelectionModel().select(1);
        mapSizeCombo.setOnAction(event -> checkCustomSizeVisibility());

        customWidthSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(5, 51, 15, 2));
        customHeightSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(5, 51, 15, 2));
        checkCustomSizeVisibility();

        // Nombre d'ennemis
        enemyCountSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 7, 3));

        // Profils des IA
        iaTypeCombo.getItems().addAll("Aléatoire", "Kamikaze (Agressive)", "Survivant (Défensive)", "Stratège (Équilibrée)");
        iaTypeCombo.getSelectionModel().select(0);

        // Algorithme de génération
        algoCombo.getItems().addAll(GenerationAlgorithm.values());
        algoCombo.setConverter(new StringConverter<>() {
            @Override public String toString(GenerationAlgorithm a) {
                if (a == null) return "";
                return switch (a) {
                    case DFS          -> "Serpent - Exploration (DFS)";
                    case RANDOM_MERGE -> "Blocs - Fusion aléatoire (Kruskal)";
                    case PRIM               -> "Étoilé - Frontière (Prim)";
                    case RECURSIVE_DIVISION -> "Salles - Division récursive";
                };
            }
            @Override public GenerationAlgorithm fromString(String s) { return null; }
        });
        algoCombo.setValue(GenerationAlgorithm.DFS);

        // Thème graphique
        themeCombo.getItems().addAll(ThemeRegistry.getInstance().all());
        themeCombo.setConverter(new StringConverter<>() {
            @Override public String toString(ThemePack t) { return t == null ? "" : t.label(); }
            @Override public ThemePack fromString(String s) { return null; }
        });
        themeCombo.setValue(ThemeRegistry.getInstance().current());
    }

    private void checkCustomSizeVisibility() {
        boolean isCustom = "Personnalisée...".equals(mapSizeCombo.getValue());
        customSizeBox.setVisible(isCustom);
        customSizeBox.setManaged(isCustom);
    }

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

        // Appliquer le thème sélectionné avant le lancement
        if (themeCombo.getValue() != null) {
            ThemeRegistry.getInstance().select(themeCombo.getValue().id());
        }

        App.launchLocalGame(finalWidth, finalHeight, 1,
                enemyCountSpinner.getValue(), iaTypeCombo.getValue(), algoCombo.getValue());
    }

    @FXML
    private void goBack() throws IOException {
        App.setRoot("MainMenu");
    }
}
