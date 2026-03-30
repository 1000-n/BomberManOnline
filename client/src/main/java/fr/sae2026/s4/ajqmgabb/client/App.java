package fr.sae2026.s4.ajqmgabb.client;

import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Point d'entrée JavaFX de l'application Bomberman client.
 * Charge la vue initiale (liste des salons) et gère la fermeture propre.
 */
public class App extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fr/sae2026/s4/ajqmgabb/client/lobby-list.fxml"));
        Parent root = loader.load();

        primaryStage.setTitle("Bomberman — SAÉ 4");
        primaryStage.setScene(new Scene(root, 800, 600));
        primaryStage.setOnCloseRequest(e -> NetworkManager.getInstance().disconnect());
        primaryStage.show();
    }

    @Override
    public void stop() {
        NetworkManager.getInstance().disconnect();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
