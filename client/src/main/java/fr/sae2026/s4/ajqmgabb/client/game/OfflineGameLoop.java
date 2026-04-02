package fr.sae2026.s4.ajqmgabb.client.game;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.audio.AudioManager;
import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.render.GameRenderer;
import fr.sae2026.s4.ajqmgabb.client.ui.AudioBar;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.GameState;
import fr.sae2026.s4.ajqmgabb.common.model.entity.*;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import javafx.animation.PauseTransition;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Boucle de jeu hors ligne (contre IA).
 *
 * Responsabilités :
 *  - Traitement des inputs joueur humain (avec speed boost)
 *  - Tick IA (même cooldown que le joueur humain)
 *  - Physique bombes / explosions / réactions en chaîne
 *  - Power-ups (botte, cœur, étoile)
 *  - Bombe nucléaire centrale
 *  - Kill reward : bombe bonus si on tue un adversaire
 *  - Détection fin de partie (victoire / défaite)
 *  - Rendu via GameRenderer
 */
public class OfflineGameLoop extends GameLoop {

    private static final long AI_TICK_COOLDOWN_NS = 150_000_000L; // 150 ms

    /**
     * Nombre de power-ups de chaque type en fonction de la surface du labyrinthe.
     * Formule : max(1, min(3, surface / 100))
     * Exemples : 13×13 → 1, 15×15 → 2, 21×21 → 4 → plafonné à 3
     */
    private int powerupCountEach() {
        int area = maze.getWidth() * maze.getHeight();
        return Math.max(1, Math.min(3, area / 100));
    }

    private final Maze                maze;
    private final PlayerView          humanPlayer;
    private final List<Player>        allPlayers;
    private final List<AIPlayer>      aiPlayers;
    private final List<BombView>      bombs      = new ArrayList<>();
    private final List<ExplosionView> explosions = new ArrayList<>();
    private final List<PowerUp>       powerUps   = new ArrayList<>();
    private final GameRenderer        renderer;
    private final Canvas              canvas;
    private final InputHandler        input      = new InputHandler();

    private NuclearBomb nuclearBomb;
    private long lastAiTickNs       = 0;
    private long lastPowerUpSpawnMs = 0; // 0 = premier spawn dès le premier tick éligible
    private long gameStartMs        = 0; // set on the first tick

    /** Intervalle entre deux spawns (ms). Fixe : 15 s. */
    private static final long POWERUP_SPAWN_INTERVAL_MS = 15_000L;
    /** Délai avant le tout premier spawn (ms). */
    private static final long POWERUP_FIRST_SPAWN_DELAY_MS = 10_000L;

    OfflineGameLoop(Maze maze, PlayerView humanPlayer,
                    List<Player> allPlayers, List<AIPlayer> aiPlayers, int tileSize) {
        this.maze        = maze;
        this.humanPlayer = humanPlayer;
        this.allPlayers  = allPlayers;
        this.aiPlayers   = aiPlayers;
        this.renderer    = new GameRenderer(maze, tileSize);
        this.canvas      = new Canvas(renderer.canvasWidth(), renderer.canvasHeight());
    }

    // -----------------------------------------------------------------------
    // Template Method — étapes
    // -----------------------------------------------------------------------

    @Override
    protected void buildScene() {
        App.setSceneRoot(new VBox(canvas, AudioBar.build()));
        App.resizeStage(renderer.canvasWidth(), renderer.canvasHeight() + 44);
        App.getMainStage().setTitle("Bomberman — Flèches : déplacer | Espace : bombe");
        AudioManager.getInstance().play();
        spawnNuclearBomb();
        // les power-ups spawneront progressivement dans onTick
    }

    @Override
    protected void setupInput() {
        input.attach(App.getScene());
    }

    @Override
    protected void onTick(long now, long nowMs) {
        if (!gameOver) {
            // Sync speed mode avec l'état actuel du joueur
            input.setSpeedMode(humanPlayer.isSpeedBoosted());

            processHumanInput(now, nowMs);
            processAiTick(now, nowMs);
        }
        updatePlayers(nowMs);
        updateBombs(nowMs);
        updatePowerUps(nowMs);
        updateNuclearBomb(nowMs);
        explosions.removeIf(exp -> !exp.isActive(nowMs));

        // Détecter un dégât reçu par le joueur humain cette frame
        if (humanPlayer.wasDamagedThisTick()) {
            renderer.triggerDamageFlash(nowMs);
        }

        renderer.render(canvas.getGraphicsContext2D(), maze, allPlayers,
                        bombs, explosions, powerUps, nuclearBomb, nowMs);

        if (!gameOver) checkGameOver();
    }

    @Override
    protected void cleanup() {
        input.detach(App.getScene());
    }

    // -----------------------------------------------------------------------
    // Initialisation power-ups & bombe nucléaire
    // -----------------------------------------------------------------------

    private void spawnNuclearBomb() {
        // Nuclear bomb now spawns automatically after 3 minutes — nothing to do at init
    }


    // -----------------------------------------------------------------------
    // Logique de tick
    // -----------------------------------------------------------------------

    private void processHumanInput(long now, long nowMs) {
        if (!humanPlayer.isAlive()) return;
        Direction dir = input.pollMove(now);
        if (dir != null) humanPlayer.move(dir, maze, new ArrayList<>(bombs), allPlayers);
        if (input.pollBomb(now)) {
            BombView b = humanPlayer.placeBomb(nowMs);
            if (b != null) {
                bombs.add(b);
                AudioManager.getInstance().playExplosion();
            }
        }
    }

    private void processAiTick(long now, long nowMs) {
        if (aiPlayers.isEmpty() || now - lastAiTickNs <= AI_TICK_COOLDOWN_NS) return;
        lastAiTickNs = now;
        List<Bomb> bombsForAI = new ArrayList<>(bombs);
        GameState state = new GameState(maze, allPlayers, bombsForAI);
        for (AIPlayer ai : aiPlayers) {
            if (!ai.getPlayer().isAlive()) continue;
            switch (ai.act(state)) {
                case MOVE_UP    -> ai.getPlayer().move(Direction.UP,    maze, bombsForAI, allPlayers);
                case MOVE_DOWN  -> ai.getPlayer().move(Direction.DOWN,  maze, bombsForAI, allPlayers);
                case MOVE_LEFT  -> ai.getPlayer().move(Direction.LEFT,  maze, bombsForAI, allPlayers);
                case MOVE_RIGHT -> ai.getPlayer().move(Direction.RIGHT, maze, bombsForAI, allPlayers);
                case PLACE_BOMB -> {
                    Bomb b = ai.getPlayer().placeBomb(nowMs);
                    if (b instanceof BombView bv) {
                        bombs.add(bv);
                        AudioManager.getInstance().playExplosion();
                    }
                }
                default -> {}
            }
        }
    }

    private void updatePlayers(long nowMs) {
        for (Player p : allPlayers) p.update(nowMs);
    }

    private void updateBombs(long nowMs) {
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
    }

    private void updatePowerUps(long nowMs) {
        // Collecte
        for (PowerUp pu : powerUps) {
            for (Player p : allPlayers) {
                pu.tryCollect(p, nowMs);
            }
        }
        // Spawn progressif
        if (lastPowerUpSpawnMs == 0) {
            // initialisation au premier tick : décale le premier spawn
            lastPowerUpSpawnMs = nowMs + POWERUP_FIRST_SPAWN_DELAY_MS - POWERUP_SPAWN_INTERVAL_MS;
            return;
        }
        if (nowMs - lastPowerUpSpawnMs >= POWERUP_SPAWN_INTERVAL_MS) {
            trySpawnOnePowerUp();
            lastPowerUpSpawnMs = nowMs;
        }
    }

    /**
     * Tente de spawner un power-up sur une case libre.
     * Plafonné à powerupCountEach() × nb types items actifs simultanément.
     */
    private void trySpawnOnePowerUp() {
        long active = powerUps.stream().filter(p -> !p.isCollected()).count();
        int maxActive = powerupCountEach() * PowerUpType.values().length;
        if (active >= maxActive) return;

        List<int[]> candidates = collectFreeCells();
        if (candidates.isEmpty()) return;

        Random rng = new Random();
        int[] pos  = candidates.get(rng.nextInt(candidates.size()));
        PowerUpType type = PowerUpType.values()[rng.nextInt(PowerUpType.values().length)];
        powerUps.add(new PowerUp(pos[0], pos[1], type));
    }

    /** Cases libres : sol, sans joueur, sans power-up actif, sans bombe nucléaire. */
    private List<int[]> collectFreeCells() {
        List<int[]> cells = new ArrayList<>();
        for (int x = 1; x < maze.getWidth() - 1; x++) {
            for (int y = 1; y < maze.getHeight() - 1; y++) {
                Cell c = maze.getCell(x, y);
                if (c.getType() != CellType.FLOOR) continue;
                // Pas de joueur dessus
                boolean occupied = false;
                for (Player p : allPlayers) {
                    if (p.isAlive() && p.getX() == x && p.getY() == y) { occupied = true; break; }
                }
                if (occupied) continue;
                // Pas de power-up actif dessus
                for (PowerUp pu : powerUps) {
                    if (!pu.isCollected() && pu.getX() == x && pu.getY() == y) { occupied = true; break; }
                }
                if (occupied) continue;
                // Pas la bombe nucléaire
                if (nuclearBomb != null && !nuclearBomb.hasExploded()
                        && nuclearBomb.getX() == x && nuclearBomb.getY() == y) continue;
                cells.add(new int[]{x, y});
            }
        }
        return cells;
    }

    private void updateNuclearBomb(long nowMs) {
        if (gameStartMs == 0) gameStartMs = nowMs;
        // Spawn the nuclear bomb at exactly 3 minutes, always at map centre
        if (nuclearBomb == null && nowMs - gameStartMs >= 180_000L) {
            nuclearBomb = NuclearBomb.spawnAtCenter(maze);
        }
        if (nuclearBomb == null || nuclearBomb.hasExploded()) return;
        boolean wasActivated = nuclearBomb.isActivated();
        nuclearBomb.tryActivate(allPlayers, nowMs);
        // Sirène au moment où quelqu'un marche dessus (une seule fois)
        if (!wasActivated && nuclearBomb.isActivated()) {
            AudioManager.getInstance().playNuclearAlarm();
        }
        List<int[]> cells = nuclearBomb.update(nowMs, maze, allPlayers);
        if (cells != null) {
            // Arrêter la sirène, jouer BigBoom, créer l'explosion visuelle
            AudioManager.getInstance().stopNuclearAlarmAndPlayBigBoom();
            Explosion baseExp = new Explosion(cells, nowMs, 2_500L);
            explosions.add(new ExplosionView(baseExp, 3)); // variant 3 = rouge/orange
        }
    }

    private void checkGameOver() {
        boolean humanDead = !humanPlayer.isAlive();
        long alive = allPlayers.stream().filter(Player::isAlive).count();
        if (!humanDead && alive > 1) return;

        gameOver = true;
        Player winner = allPlayers.stream().filter(Player::isAlive).findFirst().orElse(null);
        boolean isWinner = winner != null && winner.getId() == humanPlayer.getId();

        if (isWinner) {
            renderer.setWon(true);
            AudioManager.getInstance().playWin();
            PauseTransition delay = new PauseTransition(Duration.seconds(15));
            delay.setOnFinished(e -> App.showGameOver("", true, false));
            delay.play();
        } else {
            stop();
            String pseudo = winner == null ? "" : "IA #" + winner.getId();
            App.showGameOver(pseudo, false, false);
        }
    }
}
