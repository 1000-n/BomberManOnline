package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import javafx.fxml.FXML;
import java.io.IOException;

public class MainMenuController {
    @FXML
    private void goToOfflineConfig() throws IOException {
        App.setRoot("OfflineConfig");
    }

    @FXML
    private void goToOnlineLobbyList() throws IOException {
        App.setRoot("LobbyList");
    }
}