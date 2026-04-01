package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.JoinLobbyMessage; // Le message de ton collègue
import fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage; // Le message de confirmation
import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.io.IOException;

public class OnlineCreateLobbyController implements NetworkObserver {

    @FXML private TextField lobbyNameField;
    @FXML private ComboBox<String> mapSizeCombo;
    @FXML private HBox customSizeBox;
    @FXML private Spinner<Integer> customWidthSpinner;
    @FXML private Spinner<Integer> customHeightSpinner;
    @FXML private Spinner<Integer> maxPlayersSpinner;
    @FXML private ComboBox<GenerationAlgorithm> algoCombo;


    @FXML
    public void initialize() {
        mapSizeCombo.getItems().addAll("Petite (11x11)", "Moyenne (15x15)", "Grande (21x21)", "Personnalisée...");
        mapSizeCombo.getSelectionModel().select(1);
        mapSizeCombo.setOnAction(event -> checkCustomSizeVisibility());
        customWidthSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(5, 51, 15, 2));
        customHeightSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(5, 51, 15, 2));
        checkCustomSizeVisibility();
        SpinnerValueFactory<Integer> playerFactory = new SpinnerValueFactory.IntegerSpinnerValueFactory(2, 8, 4);
        maxPlayersSpinner.setValueFactory(playerFactory);

        // Type d'algo de génération de la map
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

        NetworkManager.getInstance().addObserver(this);

    }

    private void checkCustomSizeVisibility() {
        boolean isCustom = "Personnalisée...".equals(mapSizeCombo.getValue());
        customSizeBox.setVisible(isCustom);
        customSizeBox.setManaged(isCustom);
    }

    @FXML
    private void createLobby() {
        String lobbyName = lobbyNameField.getText().trim();
        if (lobbyName.isEmpty()) {
            lobbyName = "Salon de " + System.getProperty("user.name");
        }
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
        int maxPlayers = maxPlayersSpinner.getValue();
        System.out.println("Demande de création -> Nom: " + lobbyName + " | Taille: " + finalWidth + "x" + finalHeight + " | Max Joueurs: " + maxPlayers+ " | IA: 0");
        JoinLobbyMessage msg = new JoinLobbyMessage("", lobbyName, 0, finalWidth, finalHeight, algoCombo.getValue());
        NetworkManager.getInstance().send(msg);
    }

    @Override
    public void onMessage(Message message) {
        if (message instanceof LobbyUpdateMessage) {
            Platform.runLater(() -> {
                try {
                    NetworkManager.getInstance().removeObserver(this);
                    WaitingRoomController.setInitialData((LobbyUpdateMessage) message);
                    App.setRoot("WaitingRoom");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    @FXML
    private void cancel() throws IOException {
        NetworkManager.getInstance().removeObserver(this);
        App.setRoot("LobbyList");
    }
}