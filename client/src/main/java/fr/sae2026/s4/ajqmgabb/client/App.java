package fr.sae2026.s4.ajqmgabb.client;

import fr.sae2026.s4.ajqmgabb.client.audio.AudioManager;
import fr.sae2026.s4.ajqmgabb.client.controllers.GameController;
import fr.sae2026.s4.ajqmgabb.client.controllers.GameOverController;
import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.render.GameRenderer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AIStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AggressiveStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.GameState;
import fr.sae2026.s4.ajqmgabb.common.model.ai.MixedStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.SurvivalStrategy;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Explosion;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.factory.DFSMazeFactory;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.BombPlaceMessage;

import fr.sae2026.s4.ajqmgabb.common.network.PlayerMoveMessage;

import fr.sae2026.s4.ajqmgabb.common.network.BombExplodeMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameInitMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameStateMessage;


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

import javafx.event.EventHandler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Point d'entrée JavaFX — version locale jouable.
 *
 * Structure de la scène :
 *   VBox
 *    ├── Canvas  (rendu jeu via GameRenderer)
 *    └── HBox    (barre de volume : label + Slider)
 */
public class App extends Application {

    private static final long MOVE_COOLDOWN_NS = 150_000_000L; // 150 ms
    private static final long BOMB_COOLDOWN_NS = 300_000_000L; // 300 ms

    private static Scene scene;
    private static Stage mainStage;
    private static App   instance;

    // Dernière config locale — pour la fonctionnalité "Relancer"
    private static int    lastWidth      = 15;
    private static int    lastHeight     = 15;
    private static int    lastHumanCount = 1;
    private static int    lastAiCount    = 3;
    private static String lastIaType     = "Stratège (Équilibrée)";

    private Maze             maze;
    private PlayerView       player;
    private GameRenderer     renderer;
    private AnimationTimer   activeTimer;
    private boolean          gameOver = false;

    // Handlers d'entrée en ligne — stockés pour pouvoir les retirer au game over
    private EventHandler<KeyEvent> onlinePressHandler;
    private EventHandler<KeyEvent> onlineReleaseHandler;

    private final List<Player>        allPlayers = new ArrayList<>();
    private final List<AIPlayer>      aiPlayers  = new ArrayList<>();
    private final List<BombView>      bombs      = new ArrayList<>();
    private final List<ExplosionView> explosions = new ArrayList<>();
    private final Set<KeyCode>        pressed    = new HashSet<>();

    private long lastMoveNs   = 0;
    private long lastBombNs   = 0;
    private long lastAiTickNs = 0;

    // Mode en ligne — positions viennent du serveur
    private final Map<Integer, PlayerView> onlinePlayerViews = new HashMap<>();
    private final List<Bomb>               onlineBombs       = new ArrayList<>();
    private NetworkObserver                onlineObserver;
    private static final Player DUMMY_PLAYER = new Player(-1, 0, 0);

    @Override
    public void start(Stage stage) throws Exception {
        instance  = this;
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

    public static Scene getScene() { return scene; }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource("/" + fxml + ".fxml"));
        return fxmlLoader.load();
    }


    // -----------------------------------------------------------------------
    // Points d'entrée statiques pour les contrôleurs
    // -----------------------------------------------------------------------

    public static void launchOnlineGame(GameInitMessage initMsg) {
        if (instance != null) instance.initOnlineGameLoop(initMsg);
    }


    public static void launchLocalGame(int width, int height, int humanCount, int aiCount, String iaType) {
        if (instance != null) {
            instance.initGameLoop(width, height, humanCount, aiCount, iaType);
        }
    }

    public static void relancerPartieLocale() {
        if (instance != null) {
            instance.initGameLoop(lastWidth, lastHeight, lastHumanCount, lastAiCount, lastIaType);
        }
    }

    public static void launchOnlineGame(GameInitMessage msg) {
        if (instance != null) instance.initOnlineGameLoop(msg);
    }

    /**
     * Affiche l'écran de fin de partie. Peut être appelé depuis n'importe quel thread.
     * Arrête le timer courant et navigue vers GameOver.fxml.
     */
    public static void showGameOver(String winnerPseudo, boolean isWinner, boolean isMultiplayer) {
        if (instance != null && instance.activeTimer != null) {
            instance.activeTimer.stop();
        }
        Platform.runLater(() -> {
            try {
                // Nettoyer les handlers clavier du mode en ligne si présents
                if (instance != null) {
                    if (instance.onlinePressHandler   != null) scene.removeEventFilter(KeyEvent.KEY_PRESSED,  instance.onlinePressHandler);
                    if (instance.onlineReleaseHandler != null) scene.removeEventFilter(KeyEvent.KEY_RELEASED, instance.onlineReleaseHandler);
                    instance.onlinePressHandler   = null;
                    instance.onlineReleaseHandler = null;
                }
                FXMLLoader loader = new FXMLLoader(App.class.getResource("/GameOver.fxml"));
                Parent root = loader.load();
                GameOverController ctrl = loader.getController();
                ctrl.init(winnerPseudo, isWinner, isMultiplayer);
                scene.setRoot(root);
                mainStage.setWidth(600);
                mainStage.setHeight(400);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    private void initGameLoop(int width, int height, int humanCount, int aiCount, String iaType) {
        // Sauvegarder la config pour "Relancer"
        lastWidth = width; lastHeight = height;
        lastHumanCount = humanCount; lastAiCount = aiCount;
        lastIaType = iaType;

        // Arrêter le timer précédent s'il tourne encore
        if (activeTimer != null) { activeTimer.stop(); activeTimer = null; }
        gameOver = false;

        maze = new DFSMazeFactory().create(width, height, humanCount + aiCount);
        allPlayers.clear();
        aiPlayers.clear();
        bombs.clear();
        explosions.clear();
        pressed.clear();

        var spawns = maze.getSpawnPoints();

        // Joueur humain
        int spawnX = !spawns.isEmpty() ? spawns.get(0).getX() : 1;
        int spawnY = !spawns.isEmpty() ? spawns.get(0).getY() : 1;
        player = new PlayerView(1, spawnX, spawnY, 0);
        allPlayers.add(player);

        // Joueurs IA — aussi des PlayerView pour hériter de placeBomb() → BombView
        for (int i = 0; i < aiCount; i++) {
            int si = i + 1;
            int ax = si < spawns.size() ? spawns.get(si).getX() : 1;
            int ay = si < spawns.size() ? spawns.get(si).getY() : 1;
            PlayerView aiView = new PlayerView(100 + i, ax, ay, i + 1);
            allPlayers.add(aiView);
            AIStrategy strategy = switch (iaType) {
                case "Kamikaze (Agressive)"  -> new AggressiveStrategy();
                case "Survivant (Défensive)" -> new SurvivalStrategy();
                default                      -> new MixedStrategy();
            };
            aiPlayers.add(new AIPlayer(strategy, aiView));
        }

        renderer = new GameRenderer(maze);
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

        activeTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                long nowMs = now / 1_000_000;
                update(now, nowMs);
                if (!gameOver) {
                    renderer.render(
                        canvas.getGraphicsContext2D(),
                        maze, allPlayers, bombs, explosions, nowMs
                    );
                }
            }
        };
        activeTimer.start();
    }

    // -----------------------------------------------------------------------
    // Mode en ligne
    // -----------------------------------------------------------------------

    private void initOnlineGameLoop(GameInitMessage initMsg) {
        // Reconstruction du labyrinthe depuis les bytes serveur
        int    w     = initMsg.getMazeWidth();
        int    h     = initMsg.getMazeHeight();
        byte[] cells = initMsg.getCells();
        maze = new Maze(w, h);
        CellType[] types = CellType.values();
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                maze.getCell(x, y).setType(types[cells[y * w + x] & 0xFF]);

        // Création des PlayerView pour chaque joueur reçu
        allPlayers.clear();
        aiPlayers.clear();
        bombs.clear();
        explosions.clear();
        onlineBombs.clear();
        onlinePlayerViews.clear();
        pressed.clear();
        lastMoveNs = 0; lastBombNs = 0;

        int localId = initMsg.getLocalPlayerId();
        GameInitMessage.PlayerInfo[] infos = initMsg.getPlayers();
        for (int i = 0; i < infos.length; i++) {
            GameInitMessage.PlayerInfo info = infos[i];
            PlayerView pv = new PlayerView(info.id(), info.x(), info.y(), i % 35);
            allPlayers.add(pv);
            onlinePlayerViews.put(info.id(), pv);
            if (info.id() == localId) player = pv;
        }

        renderer = new GameRenderer(maze);
        Canvas canvas = new Canvas(renderer.canvasWidth(), renderer.canvasHeight());

        // Barre audio (identique au mode hors ligne)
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
                e.getCode() == KeyCode.UP    || e.getCode() == KeyCode.DOWN) e.consume();
        });
        volSlider.setStyle("-fx-control-inner-background: #444466;");
        volSlider.valueProperty().addListener((obs, o, n) -> audio.setVolume(n.doubleValue() / 100.0));
        HBox volumeBar = new HBox(10, muteBtn, volLabel, volSlider);
        volumeBar.setAlignment(Pos.CENTER_LEFT);
        volumeBar.setPadding(new Insets(6, 12, 6, 12));
        volumeBar.setStyle("-fx-background-color: #1a1a2e;");

        scene.setRoot(new VBox(canvas, volumeBar));
        mainStage.setTitle("Bomberman — En ligne");
        mainStage.setOnCloseRequest(e -> audio.stop());
        scene.addEventFilter(KeyEvent.KEY_PRESSED,  e -> pressed.add(e.getCode()));
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> pressed.remove(e.getCode()));
        Platform.runLater(() -> {
            double decorW = mainStage.getWidth()  - scene.getWidth();
            double decorH = mainStage.getHeight() - scene.getHeight();
            mainStage.setResizable(true);
            mainStage.setWidth(renderer.canvasWidth()  + decorW);
            mainStage.setHeight(renderer.canvasHeight() + 44 + decorH);
            mainStage.setResizable(false);
        });

        // Observer réseau pour les mises à jour serveur
        if (onlineObserver != null) NetworkManager.getInstance().removeObserver(onlineObserver);
        onlineObserver = msg -> {
            long nowMs = System.currentTimeMillis();
            if (msg instanceof GameStateMessage gs)   handleGameState(gs, nowMs);
            else if (msg instanceof BombExplodeMessage be) handleBombExplode(be, nowMs);
        };
        NetworkManager.getInstance().addObserver(onlineObserver);

        audio.play();

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                long nowMs = now / 1_000_000;
                handleOnlineInput(now, nowMs);
                for (Player p : allPlayers) p.update(nowMs);
                explosions.removeIf(exp -> !exp.isActive(nowMs));
                renderer.render(
                    canvas.getGraphicsContext2D(),
                    maze, allPlayers, onlineBombs, explosions, nowMs
                );
            }
        }.start();
    }

    /** Met à jour les joueurs et les bombes depuis le snapshot serveur. */
    private void handleGameState(GameStateMessage msg, long nowMs) {
        for (GameStateMessage.PlayerState ps : msg.getPlayers()) {
            PlayerView pv = onlinePlayerViews.get(ps.id());
            if (pv == null) continue;
            pv.setPosition(ps.x(), ps.y());
            pv.setHp(ps.hp());
        }
        // Synchro des bombes : garder celles toujours présentes, ajouter les nouvelles
        Map<Integer, Bomb> current = new HashMap<>();
        for (GameStateMessage.BombState bs : msg.getBombs()) {
            current.put(bs.id(), new Bomb(bs.x(), bs.y(), DUMMY_PLAYER, 2, nowMs));
        }
        onlineBombs.clear();
        onlineBombs.addAll(current.values());
    }

    /** Crée une ExplosionView à partir des cellules touchées envoyées par le serveur. */
    private void handleBombExplode(BombExplodeMessage msg, long nowMs) {
        int[] flat = msg.getAffectedCells();
        List<int[]> cells = new ArrayList<>(flat.length / 2);
        for (int i = 0; i + 1 < flat.length; i += 2)
            cells.add(new int[]{flat[i], flat[i + 1]});
        Explosion base = new Explosion(cells, nowMs, Explosion.DEFAULT_DURATION_MS);
        explosions.add(new ExplosionView(base, msg.getBombId() % 8));
        onlineBombs.removeIf(b -> b.getX() == (flat.length > 0 ? flat[0] : -1)); // retire la bombe visuellement
    }

    /** Envoie les inputs du joueur local au serveur (pas de physique locale). */
    private void handleOnlineInput(long now, long nowMs) {
        if (player == null || !player.isAlive()) return;
        if (now - lastMoveNs > MOVE_COOLDOWN_NS) {
            Direction dir = null;
            if      (pressed.contains(KeyCode.UP))    dir = Direction.UP;
            else if (pressed.contains(KeyCode.DOWN))  dir = Direction.DOWN;
            else if (pressed.contains(KeyCode.LEFT))  dir = Direction.LEFT;
            else if (pressed.contains(KeyCode.RIGHT)) dir = Direction.RIGHT;
            if (dir != null) {
                NetworkManager.getInstance().send(new fr.sae2026.s4.ajqmgabb.common.network.PlayerMoveMessage(dir));
                lastMoveNs = now;
            }
        }
        if (pressed.contains(KeyCode.SPACE) && now - lastBombNs > BOMB_COOLDOWN_NS) {
            NetworkManager.getInstance().send(new fr.sae2026.s4.ajqmgabb.common.network.BombPlaceMessage());
            lastBombNs = now;
        }
    }

    // -----------------------------------------------------------------------
    // Boucle de jeu (hors ligne)
    // -----------------------------------------------------------------------

    private void update(long now, long nowMs) {
        // Déplacement joueur humain
        if (player.isAlive() && now - lastMoveNs > MOVE_COOLDOWN_NS) {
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

        // Pose de bombe joueur humain
        if (player.isAlive() && pressed.contains(KeyCode.SPACE) && now - lastBombNs > BOMB_COOLDOWN_NS) {
            BombView b = player.placeBomb(nowMs);
            if (b != null) bombs.add(b);
            lastBombNs = now;
        }

        // Tick IA
        if (!aiPlayers.isEmpty() && now - lastAiTickNs > MOVE_COOLDOWN_NS) {
            List<Bomb> bombsForAI = new ArrayList<>(bombs);
            GameState state = new GameState(maze, allPlayers, bombsForAI);
            for (AIPlayer ai : aiPlayers) {
                if (!ai.getPlayer().isAlive()) continue;
                switch (ai.act(state)) {
                    case MOVE_UP    -> ai.getPlayer().move(Direction.UP,    maze, bombsForAI);
                    case MOVE_DOWN  -> ai.getPlayer().move(Direction.DOWN,  maze, bombsForAI);
                    case MOVE_LEFT  -> ai.getPlayer().move(Direction.LEFT,  maze, bombsForAI);
                    case MOVE_RIGHT -> ai.getPlayer().move(Direction.RIGHT, maze, bombsForAI);
                    case PLACE_BOMB -> {
                        // Les IA sont des PlayerView → placeBomb() retourne BombView
                        Bomb b = ai.getPlayer().placeBomb(nowMs);
                        if (b instanceof BombView bv) bombs.add(bv);
                    }
                    default -> {}
                }
            }
            lastAiTickNs = now;
        }

        // Mise à jour de tous les joueurs (recharge bombes, animation sprite)
        for (Player p : allPlayers) p.update(nowMs);

        // Mise à jour des bombes
        List<ExplosionView> nouvelles = new ArrayList<>();
        for (BombView b : bombs) {
            ExplosionView exp = b.update(nowMs, maze, allPlayers);
            if (exp != null) nouvelles.add(exp);
        }

        // Réactions en chaîne
        boolean chain = true;
        while (chain) {
            chain = false;
            for (BombView b : bombs) {
                if (b.hasExploded()) continue;
                for (ExplosionView exp : nouvelles) {
                    if (exp.containsCell(b.getX(), b.getY())) {
                        ExplosionView triggered = b.triggerChain(nowMs, maze, allPlayers);
                        if (triggered != null) { nouvelles.add(triggered); chain = true; }
                        break;
                    }
                }
            }
        }

        explosions.addAll(nouvelles);
        bombs.removeIf(BombView::hasExploded);
        explosions.removeIf(exp -> !exp.isActive(nowMs));

        // Détection fin de partie locale :
        // - le joueur humain vient de mourir (affichage immédiat, même si des IA jouent encore)
        // - ou il reste ≤ 1 joueur vivant (victoire / match nul)
        if (!gameOver && (!player.isAlive() || allPlayers.stream().filter(Player::isAlive).count() <= 1)) {
            gameOver = true;
            activeTimer.stop();
            Player winner = allPlayers.stream().filter(Player::isAlive).findFirst().orElse(null);
            boolean isWinner = winner != null && winner.getId() == player.getId();
            String pseudo = (winner == null) ? "" : isWinner ? "" : "IA #" + winner.getId();
            showGameOver(pseudo, isWinner, false);
        }
    }

    // -----------------------------------------------------------------------
    // Mode réseau — initialisation de la boucle de jeu en ligne
    // -----------------------------------------------------------------------

    private void initOnlineGameLoop(GameInitMessage msg) {
        if (activeTimer != null) { activeTimer.stop(); activeTimer = null; }
        gameOver = false;
        pressed.clear();
        lastMoveNs = 0; lastBombNs = 0;

        // Reconstruction du labyrinthe depuis les données du serveur
        int w = msg.getMazeWidth(), h = msg.getMazeHeight();
        maze = new Maze(w, h);
        byte[] cells = msg.getCells();
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                maze.getCell(x, y).setType(CellType.values()[cells[y * w + x] & 0xFF]);

        // Création des PlayerView depuis les infos d'init
        allPlayers.clear();
        List<PlayerView> playerViews = new ArrayList<>();
        int localId = msg.getLocalPlayerId();
        for (int i = 0; i < msg.getPlayers().length; i++) {
            GameInitMessage.PlayerInfo info = msg.getPlayers()[i];
            PlayerView pv = new PlayerView(info.id(), info.x(), info.y(), i);
            playerViews.add(pv);
            allPlayers.add(pv);
            if (info.id() == localId) player = pv;
        }

        List<BombView>      onlineBombs      = new ArrayList<>();
        List<ExplosionView> onlineExplosions = new ArrayList<>();

        renderer = new GameRenderer(maze);
        Canvas canvas = new Canvas(renderer.canvasWidth(), renderer.canvasHeight());
        scene.setRoot(new VBox(canvas));
        mainStage.setTitle("Bomberman — En ligne");
        Platform.runLater(() -> {
            double dW = mainStage.getWidth()  - scene.getWidth();
            double dH = mainStage.getHeight() - scene.getHeight();
            mainStage.setResizable(true);
            mainStage.setWidth(renderer.canvasWidth()  + dW);
            mainStage.setHeight(renderer.canvasHeight() + dH);
            mainStage.setResizable(false);
        });

        // Entrées clavier → messages serveur
        onlinePressHandler   = e -> pressed.add(e.getCode());
        onlineReleaseHandler = e -> pressed.remove(e.getCode());
        scene.addEventFilter(KeyEvent.KEY_PRESSED,  onlinePressHandler);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, onlineReleaseHandler);

        // GameController — reçoit les updates serveur et met à jour les listes
        GameController gc = new GameController(localId, playerViews, onlineBombs, onlineExplosions);
        NetworkManager.getInstance().addObserver(gc);

        activeTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                long nowMs = now / 1_000_000;

                // Mouvement joueur local
                if (player != null && player.isAlive() && now - lastMoveNs > MOVE_COOLDOWN_NS) {
                    Direction dir = null;
                    if      (pressed.contains(KeyCode.UP))    dir = Direction.UP;
                    else if (pressed.contains(KeyCode.DOWN))  dir = Direction.DOWN;
                    else if (pressed.contains(KeyCode.LEFT))  dir = Direction.LEFT;
                    else if (pressed.contains(KeyCode.RIGHT)) dir = Direction.RIGHT;
                    if (dir != null) {
                        NetworkManager.getInstance().send(new PlayerMoveMessage(dir));
                        lastMoveNs = now;
                    }
                }

                // Pose de bombe
                if (player != null && player.isAlive()
                        && pressed.contains(KeyCode.SPACE)
                        && now - lastBombNs > BOMB_COOLDOWN_NS) {
                    NetworkManager.getInstance().send(new BombPlaceMessage());
                    lastBombNs = now;
                }

                renderer.render(canvas.getGraphicsContext2D(),
                        maze, allPlayers, onlineBombs, onlineExplosions, nowMs);
            }
        };
        activeTimer.start();
    }
}
