package fr.sae2026.s4.ajqmgabb.client;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AggressiveStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.GameState;
import fr.sae2026.s4.ajqmgabb.common.model.ai.MixedStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.SurvivalStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Explosion;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.factory.DFSMazeFactory;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Version locale jouable — vérifie les mécaniques en conditions réelles.
 * Contrôles : flèches directionnelles = déplacement | Espace = bombe
 */
public class App extends Application {

    private static Scene scene;
    private static Stage mainStage;
    private static App instance;
    private static final int TILE = 40;

    // --- État du jeu ---
    private Maze          maze;
    private Player        player;
    private List<Player>    allPlayers = new ArrayList<>();
    private List<AIPlayer>  aiPlayers  = new ArrayList<>();
    private List<Bomb>      bombs      = new ArrayList<>();
    private List<Explosion> explosions = new ArrayList<>();

    // --- Input ---
    private final Set<KeyCode> pressed = new HashSet<>();
    private long lastMoveNs  = 0;
    private long lastBombNs  = 0;
    private long lastAiTickNs = 0;
    private static final long MOVE_COOLDOWN_NS = 150000000L; // 150 ms
    private static final long BOMB_COOLDOWN_NS = 300000000L; // 300 ms

    @Override
    public void start(Stage stage) throws IOException {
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

    public static void launchLocalGame(int width, int height, int humanCount, int aiCount, String iaType) {
        if (instance != null) {
            instance.initGameLoop(width, height, humanCount, aiCount, iaType);
        }
    }

    private void initGameLoop(int width, int height, int humanCount, int aiCount, String iaType) {
        int totalPlayers = humanCount + aiCount;
        maze   = new DFSMazeFactory().create(width, height, totalPlayers);
        allPlayers.clear();
        aiPlayers.clear();
        bombs.clear();
        explosions.clear();
        pressed.clear();

        // Joueur humain (toujours id=1, spawn 0)
        var spawns = maze.getSpawnPoints();
        int spawnX = !spawns.isEmpty() ? spawns.get(0).getX() : 1;
        int spawnY = !spawns.isEmpty() ? spawns.get(0).getY() : 1;
        player = new Player(1, spawnX, spawnY);
        allPlayers.add(player);

        // Joueurs IA
        var strategies = List.of(new AggressiveStrategy(), new SurvivalStrategy(), new MixedStrategy());
        for (int i = 0; i < aiCount; i++) {
            int si = i + 1; // spawn index (humain prend l'index 0)
            int ax = si < spawns.size() ? spawns.get(si).getX() : 1;
            int ay = si < spawns.size() ? spawns.get(si).getY() : 1;
            Player aiPlayer = new Player(100 + i, ax, ay);
            allPlayers.add(aiPlayer);
            var strategy = switch (iaType) {
                case "Kamikaze (Agressive)"  -> new AggressiveStrategy();
                case "Survivant (Défensive)" -> new SurvivalStrategy();
                default                      -> strategies.get(i % strategies.size());
            };
            aiPlayers.add(new AIPlayer(strategy, aiPlayer));
        }
        int canvasW = maze.getWidth()  * TILE;
        int canvasH = maze.getHeight() * TILE + 50; // 50 px de HUD
        Canvas canvas = new Canvas(canvasW, canvasH);
        scene.setRoot(new VBox(canvas));
        mainStage.setWidth(canvasW);
        mainStage.setHeight(canvasH + 30);
        mainStage.setTitle("Bomberman — Flèches : déplacer | Espace : bombe");
        scene.setOnKeyPressed(e  -> pressed.add(e.getCode()));
        scene.setOnKeyReleased(e -> pressed.remove(e.getCode()));
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                update(now);
                render(canvas.getGraphicsContext2D());
            }
        }.start();
    }

    // -----------------------------------------------------------------------
    // Logique de jeu
    // -----------------------------------------------------------------------

    private void update(long now) {
        long nowMs = now / 1000000;

        // Déplacement joueur humain
        if (player.isAlive() && now - lastMoveNs > MOVE_COOLDOWN_NS) {
            Direction dir = null;
            if      (pressed.contains(KeyCode.UP))    dir = Direction.UP;
            else if (pressed.contains(KeyCode.DOWN))  dir = Direction.DOWN;
            else if (pressed.contains(KeyCode.LEFT))  dir = Direction.LEFT;
            else if (pressed.contains(KeyCode.RIGHT)) dir = Direction.RIGHT;

            if (dir != null) {
                player.move(dir, maze, bombs);
                lastMoveNs = now;
            }
        }

        // Pose de bombe joueur humain
        if (player.isAlive() && pressed.contains(KeyCode.SPACE) && now - lastBombNs > BOMB_COOLDOWN_NS) {
            Bomb b = player.placeBomb(nowMs);
            if (b != null) bombs.add(b);
            lastBombNs = now;
        }

        // Tick IA (même cooldown que le joueur humain)
        if (!aiPlayers.isEmpty() && now - lastAiTickNs > MOVE_COOLDOWN_NS) {
            GameState state = new GameState(maze, allPlayers, bombs);
            for (AIPlayer ai : aiPlayers) {
                if (!ai.getPlayer().isAlive()) continue;
                switch (ai.act(state)) {
                    case MOVE_UP    -> ai.getPlayer().move(Direction.UP,    maze, bombs);
                    case MOVE_DOWN  -> ai.getPlayer().move(Direction.DOWN,  maze, bombs);
                    case MOVE_LEFT  -> ai.getPlayer().move(Direction.LEFT,  maze, bombs);
                    case MOVE_RIGHT -> ai.getPlayer().move(Direction.RIGHT, maze, bombs);
                    case PLACE_BOMB -> { Bomb b = ai.getPlayer().placeBomb(nowMs); if (b != null) bombs.add(b); }
                    default -> {}
                }
            }
            lastAiTickNs = now;
        }

        // Recharge des slots pour tous les joueurs
        for (Player p : allPlayers) p.update(nowMs);

        // Mise à jour des bombes — collecte les nouvelles explosions
        List<Explosion> nouvelles = new ArrayList<>();

        for (Bomb b : bombs) {
            Explosion exp = b.update(nowMs, maze, allPlayers);
            if (exp != null) nouvelles.add(exp);
        }

        // Réactions en chaîne
        boolean chain = true;
        while (chain) {
            chain = false;
            for (Bomb b : bombs) {
                if (b.hasExploded()) continue;
                for (Explosion exp : nouvelles) {
                    if (exp.containsCell(b.getX(), b.getY())) {
                        Explosion triggered = b.triggerChain(nowMs, maze, allPlayers);
                        if (triggered != null) { nouvelles.add(triggered); chain = true; }
                        break;
                    }
                }
            }
        }

        explosions.addAll(nouvelles);
        bombs.removeIf(Bomb::hasExploded);
        explosions.removeIf(exp -> !exp.isActive(nowMs));
    }

    // -----------------------------------------------------------------------
    // Rendu
    // -----------------------------------------------------------------------

    private void render(GraphicsContext gc) {
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, gc.getCanvas().getWidth(), gc.getCanvas().getHeight());

        // Labyrinthe
        for (int x = 0; x < maze.getWidth(); x++) {
            for (int y = 0; y < maze.getHeight(); y++) {
                Color c = switch (maze.getCell(x, y).getType()) {
                    case WALL              -> Color.web("#555555");
                    case DESTRUCTIBLE_WALL -> Color.SADDLEBROWN;
                    case FLOOR             -> Color.web("#cccccc");
                    case SPAWN             -> Color.LIGHTGREEN;
                };
                gc.setFill(c);
                gc.fillRect(x * TILE + 1, y * TILE + 1, TILE - 2, TILE - 2);
            }
        }

        // Explosions
        for (Explosion exp : explosions) {
            for (int[] cell : exp.getAffectedCells()) {
                gc.setFill(Color.ORANGE);
                gc.fillRect(cell[0] * TILE + 1, cell[1] * TILE + 1, TILE - 2, TILE - 2);
            }
        }

        // Bombes
        for (Bomb b : bombs) {
            gc.setFill(Color.BLACK);
            gc.fillOval(b.getX() * TILE + 6, b.getY() * TILE + 6, TILE - 12, TILE - 12);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(2);
            gc.strokeOval(b.getX() * TILE + 6, b.getY() * TILE + 6, TILE - 12, TILE - 12);
        }

        // Joueur humain
        if (player.isAlive()) {
            gc.setFill(Color.DODGERBLUE);
            gc.fillOval(player.getX() * TILE + 4, player.getY() * TILE + 4, TILE - 8, TILE - 8);
        } else {
            gc.setStroke(Color.RED);
            gc.setLineWidth(3);
            int px = player.getX() * TILE, py = player.getY() * TILE;
            gc.strokeLine(px + 6, py + 6, px + TILE - 6, py + TILE - 6);
            gc.strokeLine(px + TILE - 6, py + 6, px + 6, py + TILE - 6);
        }

        // Joueurs IA
        Color[] aiColors = { Color.ORANGERED, Color.MEDIUMPURPLE, Color.GOLD };
        for (int i = 0; i < aiPlayers.size(); i++) {
            Player ai = aiPlayers.get(i).getPlayer();
            if (ai.isAlive()) {
                gc.setFill(aiColors[i % aiColors.length]);
                gc.fillOval(ai.getX() * TILE + 4, ai.getY() * TILE + 4, TILE - 8, TILE - 8);
            }
        }

        // HUD
        int hudY = maze.getHeight() * TILE;
        gc.setFill(Color.web("#222222"));
        gc.fillRect(0, hudY, gc.getCanvas().getWidth(), 50);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Monospaced", 16));

        String status = player.isAlive()
                ? "PV: " + player.getHp() + "/" + player.getMaxHp()
                + "   Bombes: " + player.getAvailableBombs() + "/" + player.getMaxBombs()
                : "MORT — ferme et relance pour rejouer";
        gc.fillText(status, 10, hudY + 32);
    }
}
