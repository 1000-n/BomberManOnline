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
 * Contrôleur de l'écran de fin de partie.
 *
 * Utilisation : charger le FXML via FXMLLoader, puis appeler init()
 * avec le contexte de la partie terminée.
 *
 * Boutons affichés selon le contexte :
 *  - Multijoueur : Rejoindre le lobby | Liste des salons | Spectater (mort seulement)
 *  - Solo        : Relancer | Menu configuration
 */
public class GameOverController {

    @FXML private Label  titleLabel;
    @FXML private Label  winnerLabel;
    @FXML private Button rejoinLobbyBtn;
    @FXML private Button lobbyListBtn;
    @FXML private Button spectateBtn;
    @FXML private Button relancerBtn;
    @FXML private Button configBtn;

    /**
     * Initialise l'affichage selon le résultat et le mode de jeu.
     *
     * @param winnerPseudo pseudo du vainqueur ; vide si match nul
     * @param isWinner     true si le joueur local a gagné
     * @param isMultiplayer true en mode réseau, false en local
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
        show(spectateBtn,     isMultiplayer && !isWinner); // bouton caché par défaut pour le gagnant
        show(relancerBtn,    !isMultiplayer);
        show(configBtn,      !isMultiplayer);
    }

    // -----------------------------------------------------------------------
    // Handlers boutons
    // -----------------------------------------------------------------------

    @FXML
    private void rejoinLobby() {
        try {
            App.setRoot("WaitingRoom");
        } catch (IOException e) {
            Logger.getInstance().error("Impossible de naviguer vers WaitingRoom : " + e.getMessage());
        }
    }

    @FXML
    private void goToLobbyList() {
        try {
            NetworkManager.getInstance().send(new LeaveLobbyMessage());
            App.setRoot("LobbyList");
        } catch (IOException e) {
            Logger.getInstance().error("Impossible de naviguer vers LobbyList : " + e.getMessage());
        }
    }


    @FXML
    private void relancer() {
        App.relancerPartieLocale();
    }

    @FXML
    private void goToConfig() throws IOException {
        App.setRoot("OfflineConfig");
    }

    // -----------------------------------------------------------------------
    // Utilitaire
    // -----------------------------------------------------------------------

    private void show(Button btn, boolean visible) {
        btn.setVisible(visible);
        btn.setManaged(visible);
    }
}
