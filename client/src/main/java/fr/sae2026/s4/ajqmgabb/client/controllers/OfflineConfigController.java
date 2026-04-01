package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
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


    // NOUVEAU : Spinner pour les joueurs
    @FXML private Spinner<Integer> playerCountSpinner;

    @FXML private Spinner<Integer> enemyCountSpinner;
    @FXML private ComboBox<String> iaTypeCombo;


    @FXML private ComboBox<GenerationAlgorithm> algoCombo;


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
        SpinnerValueFactory<Integer> enemyFactory = new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 7, 3);
        enemyCountSpinner.setValueFactory(enemyFactory);

        // Profils des IA
        iaTypeCombo.getItems().addAll("Aléatoire", "Kamikaze (Agressive)", "Survivant (Défensive)", "Stratège (Équilibrée)");
        iaTypeCombo.getSelectionModel().select(0);

        // Type d'algo de génération de la map
        algoCombo.getItems().addAll(GenerationAlgorithm.values());
        algoCombo.setConverter(new StringConverter<>() {
            @Override public String toString(GenerationAlgorithm a) {
                if (a == null) return "";
                return switch (a) {
                    case DFS          -> "Serpent - Exploration (DFS)";
                    case RANDOM_MERGE -> "Blocs - Fusion aléatoire (Kruskal)";
                };
            }
            @Override public GenerationAlgorithm fromString(String s) { return null; }
        });
        algoCombo.setValue(GenerationAlgorithm.DFS);
    }

    private void checkCustomSizeVisibility() {
        boolean isCustom = "Personnalisée...".equals(mapSizeCombo.getValue());
        customSizeBox.setVisible(isCustom);
        customSizeBox.setManaged(isCustom);
    }

    @FXML
    private void startLocalGame() {
        int finalWidth;
        int finalHeight;
        if ("Personnalisée...".equals(mapSizeCombo.getValue())) {
            finalWidth = customWidthSpinner.getValue();
            finalHeight = customHeightSpinner.getValue();
        } else {
            String sizeStr = mapSizeCombo.getValue();
            String dimensions = sizeStr.substring(sizeStr.indexOf('(') + 1, sizeStr.indexOf(')'));
            String[] parts = dimensions.split("x");
            finalWidth = Integer.parseInt(parts[0]);
            finalHeight = Integer.parseInt(parts[1]);
        }
        int players = 1;
        int enemies = enemyCountSpinner.getValue();
        String iaType = iaTypeCombo.getValue();
        System.out.println("Lancement local -> Carte : " + finalWidth + "x" + finalHeight
                + " | Joueurs : " + players
                + " | IA : " + enemies + "x " + iaType);
        App.launchLocalGame(finalWidth, finalHeight, players, enemies, iaType, algoCombo.getValue());
    }

    @FXML
    private void goBack() throws IOException {
        App.setRoot("MainMenu");
    }
}