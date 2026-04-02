package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.JoinLobbyMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyUpdateMessage;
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

/**
 * Controller responsible for the online lobby creation interface.
 * This class handles user inputs to configure a new multiplayer game session,
 * including the lobby name, map dimensions, maximum number of players, and the maze generation algorithm.
 * It acts as a NetworkObserver to listen for the server's confirmation before transitioning to the waiting room.
 */
public class OnlineCreateLobbyController implements NetworkObserver {

    @FXML private TextField lobbyNameField;
    @FXML private ComboBox<String> mapSizeCombo;
    @FXML private HBox customSizeBox;
    @FXML private Spinner<Integer> customWidthSpinner;
    @FXML private Spinner<Integer> customHeightSpinner;
    @FXML private Spinner<Integer> maxPlayersSpinner;
    @FXML private ComboBox<GenerationAlgorithm> algoCombo;

    /**
     * Initializes the JavaFX controller after its root element has been completely processed.
     * This method sets up the default options for the map size combo box, configures the numerical boundaries
     * for the player and dimension spinners, and populates the algorithm selection with human-readable labels.
     * Finally, it registers this controller to listen for incoming network messages.
     */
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

        NetworkManager.getInstance().addObserver(this);
    }

    /**
     * Toggles the visibility of the custom map size input fields.
     * These fields (width and height spinners) are only displayed and managed in the layout
     * when the user explicitly selects the "Personnalisée..." (Custom) option from the size drop-down menu.
     */
    private void checkCustomSizeVisibility() {
        boolean isCustom = "Personnalisée...".equals(mapSizeCombo.getValue());
        customSizeBox.setVisible(isCustom);
        customSizeBox.setManaged(isCustom);
    }

    /**
     * Gathers all configuration data from the UI and sends a request to the server to create a new lobby.
     * If the lobby name is left blank, it dynamically defaults to the system's user name.
     * The method intelligently parses the selected map size, either extracting dimensions from the predefined
     * string format (e.g., extracting 15 and 15 from "Moyenne (15x15)") or reading values directly from the custom spinners.
     * It then dispatches a {@link JoinLobbyMessage} containing all these parameters to the network manager.
     */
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

    /**
     * Handles incoming network messages from the server.
     * When the server confirms the successful creation and joining of the new lobby by sending a
     * {@link LobbyUpdateMessage}, this method unregisters the current controller to prevent memory leaks,
     * passes the initial lobby data to the waiting room using its static "mailbox", and transitions the scene.
     * Scene changes are safely executed on the JavaFX Application Thread using {@code Platform.runLater}.
     *
     * @param message The network message received from the server.
     */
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

    /**
     * Cancels the lobby creation process and returns the user to the server browser interface.
     * It ensures that this controller is cleanly unregistered from the network observer list
     * before changing the scene, preventing ghost network listeners from accumulating.
     *
     * @throws IOException If the FXML file for the Lobby List scene cannot be loaded.
     */
    @FXML
    private void cancel() throws IOException {
        NetworkManager.getInstance().removeObserver(this);
        App.setRoot("LobbyList");
    }
}