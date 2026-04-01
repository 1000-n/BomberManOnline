package fr.sae2026.s4.ajqmgabb.client;

import fr.sae2026.s4.ajqmgabb.client.audio.AudioManager;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.controllers.GameOverController;
import fr.sae2026.s4.ajqmgabb.client.game.GameLoop;
import fr.sae2026.s4.ajqmgabb.client.game.GameLoopFactory;
import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;
import fr.sae2026.s4.ajqmgabb.common.network.GameInitMessage;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Point d'entrée JavaFX.
 *
 * Responsabilités limitées :
 *  - Cycle de vie de l'application (start)
 *  - Navigation entre vues FXML ({@link #setRoot})
 *  - API statique de lancement des boucles de jeu
 *  - Affichage de l'écran de fin de partie
 *
 * Toute logique de jeu est déléguée aux {@link GameLoop} créées par {@link GameLoopFactory}.
 */
public class App extends Application {

    private static Scene    scene;
    private static Stage    mainStage;
    private static App      instance;
    private static GameLoop currentLoop;

    // Dernière config locale — pour la fonctionnalité "Relancer"
    private static int                 lastWidth      = 15;
    private static int                 lastHeight     = 15;
    private static int                 lastHumanCount = 1;
    private static int                 lastAiCount    = 3;
    private static String              lastIaType     = "Stratège (Équilibrée)";
    private static GenerationAlgorithm lastAlgo       = GenerationAlgorithm.DFS;

    // -----------------------------------------------------------------------
    // Cycle de vie JavaFX
    // -----------------------------------------------------------------------

    @Override
    public void start(Stage stage) throws Exception {
        instance  = this;
        mainStage = stage;
        // Pré-chargement de tous les sons dès le lancement (évite tout freeze en jeu)
        new Thread(() -> AudioManager.getInstance(), "audio-preload").start();
        scene = new Scene(loadFXML("MainMenu"), 610, 730);
        stage.setTitle("Bomberman - Launcher");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setOnCloseRequest(e -> {
            NetworkManager.getInstance().disconnect();
            AudioManager.getInstance().stop();
        });
        stage.show();
        resizeStage(610, 730);
    }

    // -----------------------------------------------------------------------
    // Navigation FXML
    // -----------------------------------------------------------------------

    public static void setRoot(String fxml) throws IOException {
        Parent root = loadFXML(fxml);
        scene.setRoot(root);
        if ("MainMenu".equals(fxml)) {
            resizeStage(610, 730);
        } else {
            double w = root.prefWidth(-1);
            double h = root.prefHeight(-1);
            resizeStage(w > 0 ? w : 600, h > 0 ? h : 400);
        }
    }

    /** Remplace la racine de la scène par un nœud JavaFX (mode jeu). */
    public static void setSceneRoot(Parent root) {
        scene.setRoot(root);
    }

    public static Scene getScene()    { return scene; }
    public static Stage getMainStage(){ return mainStage; }

    /**
     * Redimensionne la fenêtre en tenant compte des décorations OS.
     * Doit être appelé après que la scène soit affichée (enveloppé dans Platform.runLater).
     */
    public static void resizeStage(double contentWidth, double contentHeight) {
        Platform.runLater(() -> {
            double dW = mainStage.getWidth()  - scene.getWidth();
            double dH = mainStage.getHeight() - scene.getHeight();
            mainStage.setResizable(true);
            mainStage.setWidth(contentWidth  + dW);
            mainStage.setHeight(contentHeight + dH);
            mainStage.setResizable(false);
        });
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/" + fxml + ".fxml"));
        return loader.load();
    }

    // -----------------------------------------------------------------------
    // API statique pour les contrôleurs
    // -----------------------------------------------------------------------

    public static void launchLocalGame(int width, int height, int humanCount, int aiCount,
                                       String iaType, GenerationAlgorithm algo) {
        if (instance == null) return;
        lastWidth = width; lastHeight = height;
        lastHumanCount = humanCount; lastAiCount = aiCount;
        lastIaType = iaType; lastAlgo = algo;
        switchLoop(GameLoopFactory.createOffline(width, height, humanCount, aiCount, iaType, algo));
    }

    public static void relancerPartieLocale() {
        if (instance == null) return;
        switchLoop(GameLoopFactory.createOffline(lastWidth, lastHeight, lastHumanCount, lastAiCount, lastIaType, lastAlgo));
    }

    public static void launchOnlineGame(GameInitMessage msg) {
        if (instance == null) return;
        switchLoop(GameLoopFactory.createOnline(msg));
    }

    /**
     * Affiche l'écran de fin de partie. Thread-safe (peut être appelé hors JavaFX).
     * Arrête la boucle courante et navigue vers GameOver.fxml.
     */
    public static void showGameOver(String winnerPseudo, boolean isWinner, boolean isMultiplayer) {
        if (currentLoop != null) currentLoop.stop();
        AudioManager.getInstance().stopWin();
        Platform.runLater(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(App.class.getResource("/GameOver.fxml"));
                Parent root = loader.load();
                GameOverController ctrl = loader.getController();
                ctrl.init(winnerPseudo, isWinner, isMultiplayer);
                scene.setRoot(root);
                resizeStage(600, 420);
            } catch (IOException e) {
                Logger.getInstance().error("Impossible de charger GameOver.fxml : " + e.getMessage());
            }
        });
        AudioManager.getInstance().pause();
    }

    // -----------------------------------------------------------------------
    // Utilitaire interne
    // -----------------------------------------------------------------------

    private static void switchLoop(GameLoop newLoop) {
        if (currentLoop != null) currentLoop.stop();
        AudioManager.getInstance().stopWin(); // coupe la victoire si on relance
        currentLoop = newLoop;
        currentLoop.start();
    }
}
