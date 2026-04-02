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
 * The primary JavaFX Application entry point and view coordinator.
 * <p>
 * This class follows the <b>Mediator Pattern</b>, acting as a central hub for navigating
 * between different FXML menus and the active game session. It is responsible for:
 * <ul>
 * <li>Managing the global JavaFX {@link Stage} and {@link Scene}.</li>
 * <li>Handling window resizing logic to accommodate different maze sizes.</li>
 * <li>Persisting the "Last Known Configuration" to allow for quick "Replay" functionality.</li>
 * <li>Coordinating the transition between Menu states and Game states.</li>
 * </ul>
 * <p>
 * <b>Architectural Note:</b> To keep the code decoupled, this class performs no game logic itself.
 * Instead, it delegates all gameplay execution to {@link GameLoop} instances provided by
 * the {@link GameLoopFactory}.
 */
public class App extends Application {

    private static Scene    scene;
    private static Stage    mainStage;
    private static App      instance;

    /** The currently active game loop. Null if the user is in a menu. */
    private static GameLoop currentLoop;

    // --- Last Local Configuration (Persistence for the "Restart" button) ---
    private static int                 lastWidth      = 15;
    private static int                 lastHeight     = 15;
    private static int                 lastHumanCount = 1;
    private static int                 lastAiCount    = 3;
    private static String              lastIaType     = "Stratège (Équilibrée)";
    private static GenerationAlgorithm lastAlgo       = GenerationAlgorithm.DFS;

    // -----------------------------------------------------------------------
    // JavaFX Lifecycle
    // -----------------------------------------------------------------------

    /**
     * Initializes the main application window.
     * <p>
     * <b>Optimization:</b> This method spawns a background thread to pre-load
     * the {@link AudioManager}. Pre-loading sounds at startup prevents the game
     * from stuttering (freezing) the first time a bomb explodes or a player moves.
     */
    @Override
    public void start(Stage stage) throws Exception {
        instance  = this;
        mainStage = stage;

        // Asynchronous audio pre-loading
        new Thread(() -> AudioManager.getInstance(), "audio-preload").start();

        // Load the initial menu
        scene = new Scene(loadFXML("MainMenu"), 610, 730);
        stage.setTitle("Bomberman - Launcher");
        stage.setScene(scene);
        stage.setResizable(false);

        // Clean cleanup on window close
        stage.setOnCloseRequest(e -> {
            NetworkManager.getInstance().disconnect();
            AudioManager.getInstance().stop();
        });

        stage.show();
        resizeStage(610, 730);
    }

    // -----------------------------------------------------------------------
    // Navigation and View Management
    // -----------------------------------------------------------------------

    /**
     * Replaces the current scene content with a new FXML view.
     * @param fxml The name of the FXML file (without extension) in the resources folder.
     */
    public static void setRoot(String fxml) throws IOException {
        Parent root = loadFXML(fxml);
        scene.setRoot(root);

        // Standard menu size vs. dynamic content size
        if ("MainMenu".equals(fxml)) {
            resizeStage(610, 730);
        } else {
            double w = root.prefWidth(-1);
            double h = root.prefHeight(-1);
            resizeStage(w > 0 ? w : 600, h > 0 ? h : 400);
        }
    }

    /** Overrides the scene root directly (used by the GameRenderer to display the canvas). */
    public static void setSceneRoot(Parent root) {
        scene.setRoot(root);
    }

    public static Scene getScene()    { return scene; }
    public static Stage getMainStage(){ return mainStage; }

    /**
     * Adjusts the Stage size based on the content, accounting for OS-specific window borders.
     * <p>
     * <b>Pedagogical Note:</b> This uses {@code Platform.runLater()} to ensure the resize
     * happens after JavaFX has finished its current layout pass, avoiding visual flickering
     * or incorrect window dimensions.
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
    // Gameplay Entry Points (Static API)
    // -----------------------------------------------------------------------

    /** Starts a local offline match against AI. */
    public static void launchLocalGame(int width, int height, int humanCount, int aiCount,
                                       String iaType, GenerationAlgorithm algo) {
        if (instance == null) return;

        // Store config for the "Restart" feature
        lastWidth = width; lastHeight = height;
        lastHumanCount = humanCount; lastAiCount = aiCount;
        lastIaType = iaType; lastAlgo = algo;

        switchLoop(GameLoopFactory.createOffline(width, height, humanCount, aiCount, iaType, algo));
    }

    /** Re-launches a local game using the settings from the previous match. */
    public static void relancerPartieLocale() {
        if (instance == null) return;
        switchLoop(GameLoopFactory.createOffline(lastWidth, lastHeight, lastHumanCount, lastAiCount, lastIaType, lastAlgo));
    }

    /** Initializes an online game session based on the server's initialization message. */
    public static void launchOnlineGame(GameInitMessage msg) {
        if (instance == null) return;
        switchLoop(GameLoopFactory.createOnline(msg));
    }

    /**
     * Transitions from the Game state to the Game Over screen.
     * <p>
     * This method is thread-safe; it stops the active game engine and uses
     * {@code Platform.runLater()} to safely load and display the FXML result screen.
     *
     * @param winnerPseudo  The nickname of the winner.
     * @param isWinner      True if the local player is the winner.
     * @param isMultiplayer True if the match was played online.
     */
    public static void showGameOver(String winnerPseudo, boolean isWinner, boolean isMultiplayer) {
        if (currentLoop != null) currentLoop.stop();

        AudioManager.getInstance().stopWin();

        Platform.runLater(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(App.class.getResource("/GameOver.fxml"));
                Parent root = loader.load();

                // Manually initialize the controller with data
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
    // Internal Loop Management
    // -----------------------------------------------------------------------

    /**
     * Safely shuts down the old game loop and begins the new one.
     * This ensures that only one set of physics and rendering is active at any time.
     */
    private static void switchLoop(GameLoop newLoop) {
        if (currentLoop != null) {
            currentLoop.stop();
        }

        AudioManager.getInstance().stopWin();
        currentLoop = newLoop;
        currentLoop.start();
    }
}