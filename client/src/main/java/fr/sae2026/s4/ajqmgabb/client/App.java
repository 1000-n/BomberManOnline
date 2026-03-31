package fr.sae2026.s4.ajqmgabb.client;

import fr.sae2026.s4.ajqmgabb.client.audio.AudioManager;
import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.render.GameRenderer;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.factory.DFSMazeFactory;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Point d'entrée JavaFX — version locale jouable.
 *
 * Structure de la scène :
 *   VBox
 *    ├── Canvas  (rendu jeu via GameRenderer)
 *    └── HBox    (barre de volume : label + Slider)
 *
 * Le Slider est un composant JavaFX natif placé SOUS le canvas dans la VBox.
 * On ne peut pas le dessiner sur le Canvas (ce ne sont pas des primitives
 * graphiques), donc on l'intègre dans le layout JavaFX classique.
 * Le slider bind sa valeur directement à AudioManager.setVolume().
 *
 * La musique démarre dès le lancement et boucle indéfiniment via AudioManager.
 */
public class App extends Application {

    private static final long MOVE_COOLDOWN_NS = 150000000L;
    private static final long BOMB_COOLDOWN_NS = 300000000L;

    private static Scene scene;
    private static Stage mainStage;
    private static App instance;

    private Maze         maze;
    private PlayerView   player;
    private GameRenderer renderer;

    private final List<BombView>      bombs      = new ArrayList<>();
    private final List<ExplosionView> explosions = new ArrayList<>();
    private final Set<KeyCode>        pressed    = new HashSet<>();

    private long lastMoveNs = 0;
    private long lastBombNs = 0;

    @Override
    public void start(Stage stage) throws Exception {
        instance = this;
        mainStage = stage;
        scene = new Scene(loadFXML("MainMenu"), 600, 400);
        stage.setTitle("Bomberman - Launcher");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
        mainStage.setWidth(600);
        mainStage.setHeight(400);
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource("/" + fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static void launchLocalGame(int width, int height, int totalPlayers) {
        if (instance != null) {
            instance.initGameLoop(width, height, totalPlayers);
        }
    }

    private void initGameLoop(int width, int height, int totalPlayers) {
        maze     = new DFSMazeFactory().create(width, height, totalPlayers);
        player   = new PlayerView(1, 1, 1, 0);
        renderer = new GameRenderer(maze);
        bombs.clear();
        explosions.clear();
        pressed.clear();

        Canvas canvas = new Canvas(renderer.canvasWidth(), renderer.canvasHeight());

        // --- Barre audio ---
        AudioManager audio = AudioManager.getInstance();

        Button muteBtn = new Button("🔊");
        muteBtn.setStyle("-fx-font-size: 16; -fx-background-color: #444466; -fx-text-fill: white; -fx-cursor: hand;");
        muteBtn.setOnAction(e -> {
            audio.toggleMute();
            muteBtn.setText(audio.isMuted() ? "🔇" : "🔊");
        });

        Label volLabel = new Label("Volume");
        volLabel.setTextFill(Color.WHITE);
        volLabel.setStyle("-fx-font-family: Monospaced; -fx-font-size: 13;");

        Slider volSlider = new Slider(0, 100, 50);
        volSlider.setPrefWidth(160);
        volSlider.setShowTickMarks(false);
        volSlider.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.LEFT  || e.getCode() == KeyCode.RIGHT ||
                e.getCode() == KeyCode.UP    || e.getCode() == KeyCode.DOWN) {
                e.consume();
            }
        });
        volSlider.setStyle("-fx-control-inner-background: #444466;");
        volSlider.valueProperty().addListener((obs, oldVal, newVal) ->
            audio.setVolume(newVal.doubleValue() / 100.0)
        );

        HBox volumeBar = new HBox(10, muteBtn, volLabel, volSlider);
        volumeBar.setAlignment(Pos.CENTER_LEFT);
        volumeBar.setPadding(new Insets(6, 12, 6, 12));
        volumeBar.setStyle("-fx-background-color: #1a1a2e;");

        scene.setRoot(new VBox(canvas, volumeBar));
        mainStage.setTitle("Bomberman — Flèches : déplacer | Espace : bombe");
        mainStage.setOnCloseRequest(e -> audio.stop());
        scene.addEventFilter(KeyEvent.KEY_PRESSED,  e -> pressed.add(e.getCode()));
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> pressed.remove(e.getCode()));
        Platform.runLater(() -> {
            double decorW = mainStage.getWidth()  - scene.getWidth();
            double decorH = mainStage.getHeight() - scene.getHeight();
            mainStage.setResizable(true);
            mainStage.setWidth(renderer.canvasWidth()  + decorW);
            mainStage.setHeight(renderer.canvasHeight() + 44 + decorH); // 44 = barre audio
            mainStage.setResizable(false);
        });

        audio.play();

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                long nowMs = now / 1000000;
                update(now, nowMs);
                renderer.render(
                    canvas.getGraphicsContext2D(),
                    maze,
                    List.of(player),
                    bombs,
                    explosions,
                    nowMs
                );
            }
        }.start();
    }

    // -----------------------------------------------------------------------
    // Boucle de jeu
    // -----------------------------------------------------------------------

    private void update(long now, long nowMs) {
        if (!player.isAlive()) return;

        if (now - lastMoveNs > MOVE_COOLDOWN_NS) {
            Direction dir = null;
            if      (pressed.contains(KeyCode.UP))    dir = Direction.UP;
            else if (pressed.contains(KeyCode.DOWN))  dir = Direction.DOWN;
            else if (pressed.contains(KeyCode.LEFT))  dir = Direction.LEFT;
            else if (pressed.contains(KeyCode.RIGHT)) dir = Direction.RIGHT;

            if (dir != null) {
                player.move(dir, maze, new ArrayList<>(bombs));
                lastMoveNs = now;
            }
        }

        if (pressed.contains(KeyCode.SPACE) && now - lastBombNs > BOMB_COOLDOWN_NS) {
            BombView b = player.placeBomb(nowMs);
            if (b != null) bombs.add(b);
            lastBombNs = now;
        }

        player.update(nowMs);

        List<Player> players = List.of(player);
        List<ExplosionView> nouvelles = new ArrayList<>();

        for (BombView b : bombs) {
            ExplosionView exp = b.update(nowMs, maze, players);
            if (exp != null) nouvelles.add(exp);
        }

        boolean chain = true;
        while (chain) {
            chain = false;
            for (BombView b : bombs) {
                if (b.hasExploded()) continue;
                for (ExplosionView exp : nouvelles) {
                    if (exp.containsCell(b.getX(), b.getY())) {
                        ExplosionView triggered = b.triggerChain(nowMs, maze, players);
                        if (triggered != null) { nouvelles.add(triggered); chain = true; }
                        break;
                    }
                }
            }
        }

        explosions.addAll(nouvelles);
        bombs.removeIf(BombView::hasExploded);
        explosions.removeIf(exp -> !exp.isActive(nowMs));
    }
}
