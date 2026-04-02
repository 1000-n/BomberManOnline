package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.common.network.LeaveLobbyMessage;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import java.io.IOException;

/**
 * Controller responsible for the post-match "Game Over" screen.
 * This class dynamically adapts the user interface depending on the context of the finished game.
 * It displays different victory or defeat messages, and strategically hides or shows
 * navigation buttons based on whether the match was played locally (Solo) or online (Multiplayer).
 * * Usage: Load the FXML via FXMLLoader, then immediately call {@link #init(String, boolean, boolean)}
 * to inject the match results before displaying the scene.
 */
public class GameOverController {

    @FXML private Label  titleLabel;
    @FXML private Label  winnerLabel;
    @FXML private Button rejoinLobbyBtn;
    @FXML private Button lobbyListBtn;
    @FXML private Button relancerBtn;
    @FXML private Button configBtn;

    /**
     * Initializes the screen's visual state based on the match outcome and the game mode.
     * It dynamically alters the CSS styling of the title (gold for victory, red for defeat)
     * and displays the appropriate winner's name. It also uses the {@link #show(Button, boolean)}
     * utility to filter the visible buttons so the user only sees navigation options relevant
     * to their current game mode.
     *
     * @param winnerPseudo  The pseudonym of the winning player; can be null or empty in the event of a draw.
     * @param isWinner      {@code true} if the local player won the match, {@code false} otherwise.
     * @param isMultiplayer {@code true} if the match was played on the network, {@code false} for a local offline game.
     */
    public void init(String winnerPseudo, boolean isWinner, boolean isMultiplayer) {
        if (isWinner) {
            titleLabel.setText("Victoire !");
            titleLabel.setStyle(titleLabel.getStyle() + "-fx-text-fill: #ffd700;");
            winnerLabel.setText("Tu as remporté la partie !");
        } else {
            titleLabel.setText("Défaite");
            titleLabel.setStyle(titleLabel.getStyle() + "-fx-text-fill: #cc4444;");
            String name = (winnerPseudo == null || winnerPseudo.isBlank()) ? "Match nul" : winnerPseudo;
            winnerLabel.setText("Vainqueur : " + name);
        }

        show(rejoinLobbyBtn,  isMultiplayer);
        show(lobbyListBtn,    isMultiplayer);
        show(relancerBtn,    !isMultiplayer);
        show(configBtn,      !isMultiplayer);
    }

    /**
     * Returns the player to the multiplayer waiting room (Lobby) to prepare for a rematch.
     * This is only available if the previous game was played online.
     */
    @FXML
    private void rejoinLobby() {
        try {
            App.setRoot("WaitingRoom");
        } catch (IOException e) {
            Logger.getInstance().error("Impossible de naviguer vers WaitingRoom : " + e.getMessage());
        }
    }

    /**
     * Exits the current multiplayer lobby and returns the user to the server browser.
     * To ensure network synchronization, it explicitly sends a {@link LeaveLobbyMessage}
     * to the server before transitioning the scene, preventing ghost players in the server registry.
     */
    @FXML
    private void goToLobbyList() {
        try {
            NetworkManager.getInstance().send(new LeaveLobbyMessage());
            App.setRoot("LobbyList");
        } catch (IOException e) {
            Logger.getInstance().error("Impossible de naviguer vers LobbyList : " + e.getMessage());
        }
    }

    /**
     * Instantly restarts a local offline match using the exact same configuration
     * (map size, AI count, etc.) that was used in the previous game.
     */
    @FXML
    private void relancer() {
        App.relancerPartieLocale();
    }

    /**
     * Returns the player to the offline configuration screen to adjust the game parameters
     * (like map size or AI difficulty) before starting a new local match.
     *
     * @throws IOException If the FXML file for the Offline Config scene cannot be loaded.
     */
    @FXML
    private void goToConfig() throws IOException {
        App.setRoot("OfflineConfig");
    }

    /**
     * Helper method to toggle the visibility and layout presence of a JavaFX Button.
     * Using {@code setManaged(visible)} ensures that when the button is hidden,
     * it also completely collapses and stops taking up empty space in the layout container (like a VBox or HBox).
     *
     * @param btn     The JavaFX button to modify.
     * @param visible {@code true} to display the button and allocate layout space, {@code false} to hide and collapse it.
     */
    private void show(Button btn, boolean visible) {
        btn.setVisible(visible);
        btn.setManaged(visible);
    }
}