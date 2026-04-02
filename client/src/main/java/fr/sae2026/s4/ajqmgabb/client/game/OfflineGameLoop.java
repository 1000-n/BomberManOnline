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
 * Concrete implementation of the GameLoop for local, single-player offline matches against AI.
 * <p>
 * Unlike the online mode where the server dictates everything, this class acts as both the
 * client renderer AND the authoritative server. It is fully responsible for all game logic:
 * <ul>
 * <li>Polling human inputs and enforcing movement cooldowns.</li>
 * <li>Calculating AI decision-making ticks.</li>
 * <li>Resolving entity physics (bomb timers, explosions, and chain reactions).</li>
 * <li>Managing the progressive, dynamic spawning and collection of Power-Ups.</li>
 * <li>Handling the Nuclear Bomb event.</li>
 * <li>Detecting win/loss conditions and triggering the appropriate UI sequences.</li>
 * </ul>
 */
public class OfflineGameLoop extends GameLoop {

    /** Cooldown timer to prevent the AI from making decisions too quickly (150 milliseconds). */
    private static final long AI_TICK_COOLDOWN_NS = 150_000_000L;

    /** Interval between two consecutive power-up spawns (15 seconds). */
    private static final long POWERUP_SPAWN_INTERVAL_MS = 15_000L;

    /** Initial delay before the very first power-up spawns on the map (10 seconds). */
    private static final long POWERUP_FIRST_SPAWN_DELAY_MS = 10_000L;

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

    /** Timestamp tracker for power-up spawns. 0 indicates the system hasn't initialized the first delay yet. */
    private long lastPowerUpSpawnMs = 0;

    /**
     * Constructs the offline game loop with all necessary entities pre-initialized.
     *
     * @param maze        The procedurally generated maze structure.
     * @param humanPlayer The local player's character.
     * @param allPlayers  A combined list of both human and AI players for collision checks.
     * @param aiPlayers   The list of AI controllers that need to be ticked.
     * @param tileSize    The dynamically calculated pixel size for the grid.
     */
    OfflineGameLoop(Maze maze, PlayerView humanPlayer,
                    List<Player> allPlayers, List<AIPlayer> aiPlayers, int tileSize) {
        this.maze        = maze;
        this.humanPlayer = humanPlayer;
        this.allPlayers  = allPlayers;
        this.aiPlayers   = aiPlayers;
        this.renderer    = new GameRenderer(maze, tileSize);
        this.canvas      = new Canvas(renderer.canvasWidth(), renderer.canvasHeight());
    }

    /**
     * Dynamically calculates the maximum number of each type of power-up that can exist
     * simultaneously, scaling based on the total surface area of the maze.
     * <p>
     * Formula: {@code max(1, min(3, area / 100))}
     * Examples: 13x13 map -> 1 max, 15x15 map -> 2 max, 21x21 map -> 4 (capped at 3).
     *
     * @return The maximum allowed instances per power-up type.
     */
    private int powerupCountEach() {
        int area = maze.getWidth() * maze.getHeight();
        return Math.max(1, Math.min(3, area / 100));
    }

    @Override
    protected void buildScene() {
        App.setSceneRoot(new VBox(canvas, AudioBar.build()));
        App.resizeStage(renderer.canvasWidth(), renderer.canvasHeight() + 44);
        App.getMainStage().setTitle("Bomberman — Flèches : déplacer | Espace : bombe");
        AudioManager.getInstance().play();
        spawnNuclearBomb();
        // Note: Standard power-ups are not spawned here; they spawn progressively in onTick().
    }

    @Override
    protected void setupInput() {
        input.attach(App.getScene());
    }

    /**
     * The core heartbeat of the offline game, executed by the JavaFX AnimationTimer.
     * Processes inputs, updates all entities, handles physical interactions, and renders the frame.
     */
    @Override
    protected void onTick(long now, long nowMs) {
        if (!gameOver) {
            // Synchronize the input handler's cooldown with the player's active speed boost status
            input.setSpeedMode(humanPlayer.isSpeedBoosted());

            processHumanInput(now, nowMs);
            processAiTick(now, nowMs);
        }

        // Entity physics and logic updates
        updatePlayers(nowMs);
        updateBombs(nowMs);
        updatePowerUps(nowMs);
        updateNuclearBomb(nowMs);

        // Purge explosions that have exceeded their duration
        explosions.removeIf(exp -> !exp.isActive(nowMs));

        // Trigger visual feedback if the human took damage this exact frame
        if (humanPlayer.wasDamagedThisTick()) {
            renderer.triggerDamageFlash(nowMs);
        }

        // Push the calculated state to the graphics context
        renderer.render(canvas.getGraphicsContext2D(), maze, allPlayers,
                bombs, explosions, powerUps, nuclearBomb, nowMs);

        if (!gameOver) checkGameOver();
    }

    @Override
    protected void cleanup() {
        input.detach(App.getScene());
    }

    /**
     * Rolls a 30% random chance to spawn the special Nuclear Bomb at the center of the maze.
     * If the roll fails, the reference remains null, which is safely handled by the renderer and update logic.
     */
    private void spawnNuclearBomb() {
        // Nuclear bomb now spawns automatically after 3 minutes — nothing to do at init
    }

    /**
     * Polls the keyboard inputs to move the human player or drop a bomb.
     */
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

    /**
     * Evaluates the decision-making algorithms for all AI opponents.
     * Uses the AI tick cooldown to prevent the AI from making superhuman, micro-second decisions.
     */
    private void processAiTick(long now, long nowMs) {
        if (aiPlayers.isEmpty() || now - lastAiTickNs <= AI_TICK_COOLDOWN_NS) return;
        lastAiTickNs = now;

        // Package the current world state to pass to the AI strategies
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

    /**
     * Processes bomb detonation timers and handles complex chain reactions.
     * If an explosion's radius touches an unexploded bomb, that bomb detonates immediately.
     * A while loop is used because detonating a second bomb might trigger a third, and so on.
     */
    private void updateBombs(long nowMs) {
        List<ExplosionView> nouvelles = new ArrayList<>();

        // Phase 1: Normal detonations based on time
        for (BombView b : bombs) {
            ExplosionView exp = b.update(nowMs, maze, allPlayers);
            if (exp != null) nouvelles.add(exp);
        }

        // Phase 2: Chain Reactions
        boolean chain = true;
        while (chain) {
            chain = false;
            for (BombView b : bombs) {
                if (b.hasExploded()) continue; // Skip already processed bombs

                for (ExplosionView exp : nouvelles) {
                    // Check if an explosion overlaps with this bomb's coordinates
                    if (exp.containsCell(b.getX(), b.getY())) {
                        ExplosionView triggered = b.triggerChain(nowMs, maze, allPlayers);
                        if (triggered != null) {
                            nouvelles.add(triggered);
                            chain = true; // Loop again to see if THIS new explosion triggers anything else
                        }
                        break;
                    }
                }
            }
        }

        explosions.addAll(nouvelles);
        bombs.removeIf(BombView::hasExploded);
    }

    /**
     * Handles the collection of existing power-ups and governs the time-based spawning of new ones.
     */
    private void updatePowerUps(long nowMs) {
        // Step 1: Collision detection for collection
        for (PowerUp pu : powerUps) {
            for (Player p : allPlayers) {
                pu.tryCollect(p, nowMs);
            }
        }

        // Step 2: Progressive spawning logic
        if (lastPowerUpSpawnMs == 0) {
            // Setup the initial delay on the very first tick
            lastPowerUpSpawnMs = nowMs + POWERUP_FIRST_SPAWN_DELAY_MS - POWERUP_SPAWN_INTERVAL_MS;
            return;
        }

        if (nowMs - lastPowerUpSpawnMs >= POWERUP_SPAWN_INTERVAL_MS) {
            trySpawnOnePowerUp();
            lastPowerUpSpawnMs = nowMs;
        }
    }

    /**
     * Attempts to drop a random power-up on an empty floor cell.
     * Execution is blocked if the maximum cap for active power-ups has been reached.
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

    /**
     * Scans the maze to compile a list of fully unoccupied floor cells.
     * Guarantees that items won't spawn inside walls, on top of players, on existing items, or on the nuke.
     *
     * @return A list of valid [x, y] coordinate pairs.
     */
    private List<int[]> collectFreeCells() {
        List<int[]> cells = new ArrayList<>();
        for (int x = 1; x < maze.getWidth() - 1; x++) {
            for (int y = 1; y < maze.getHeight() - 1; y++) {
                Cell c = maze.getCell(x, y);
                if (c.getType() != CellType.FLOOR) continue;

                boolean occupied = false;

                // Check against players
                for (Player p : allPlayers) {
                    if (p.isAlive() && p.getX() == x && p.getY() == y) { occupied = true; break; }
                }
                if (occupied) continue;

                // Check against existing power-ups
                for (PowerUp pu : powerUps) {
                    if (!pu.isCollected() && pu.getX() == x && pu.getY() == y) { occupied = true; break; }
                }
                if (occupied) continue;

                // Check against the nuclear bomb
                if (nuclearBomb != null && !nuclearBomb.hasExploded()
                        && nuclearBomb.getX() == x && nuclearBomb.getY() == y) continue;

                cells.add(new int[]{x, y});
            }
        }
        return cells;
    }

    /**
     * Handles the specific activation trigger and massive detonation of the Nuclear Bomb.
     */
    private void updateNuclearBomb(long nowMs) {
        if (gameStartMs == 0) gameStartMs = nowMs;
        // Spawn the nuclear bomb at exactly 3 minutes, always at map centre
        if (nuclearBomb == null && nowMs - gameStartMs >= 180_000L) {
            nuclearBomb = NuclearBomb.spawnAtCenter(maze);
        }
        if (nuclearBomb == null || nuclearBomb.hasExploded()) return;

        boolean wasActivated = nuclearBomb.isActivated();
        nuclearBomb.tryActivate(allPlayers, nowMs);

        // Play the alarm sound the exact moment a player steps on it
        if (!wasActivated && nuclearBomb.isActivated()) {
            AudioManager.getInstance().playNuclearAlarm();
        }

        List<int[]> cells = nuclearBomb.update(nowMs, maze, allPlayers);
        if (cells != null) {
            // Stop the siren, play the boom, and spawn the giant red explosion view
            AudioManager.getInstance().stopNuclearAlarmAndPlayBigBoom();
            Explosion baseExp = new Explosion(cells, nowMs, 2_500L);
            explosions.add(new ExplosionView(baseExp, 3)); // Variant 3 = red/orange sprite
        }
    }

    /**
     * Evaluates whether the game has reached a terminal state (Win or Loss).
     * If the human player dies, it's an instant loss. If the human is the last one standing,
     * it initiates a 15-second victory celebration phase before showing the Game Over screen.
     */
    private void checkGameOver() {
        boolean humanDead = !humanPlayer.isAlive();
        long alive = allPlayers.stream().filter(Player::isAlive).count();

        // Game continues if the human is alive and there are still enemies
        if (!humanDead && alive > 1) return;

        gameOver = true;
        Player winner = allPlayers.stream().filter(Player::isAlive).findFirst().orElse(null);
        boolean isWinner = winner != null && winner.getId() == humanPlayer.getId();

        if (isWinner) {
            // Victory State: Trigger the celebration flag, play music, and wait 15 seconds
            renderer.setWon(true);
            AudioManager.getInstance().playWin();

            PauseTransition delay = new PauseTransition(Duration.seconds(15));
            delay.setOnFinished(e -> App.showGameOver("", true, false));
            delay.play();
        } else {
            // Defeat State: Immediately stop the loop and show the game over screen
            stop();
            String pseudo = winner == null ? "" : "IA #" + winner.getId();
            App.showGameOver(pseudo, false, false);
        }
    }
}
