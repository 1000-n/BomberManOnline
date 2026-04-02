package fr.sae2026.s4.ajqmgabb.server.game;

import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.Action;
import fr.sae2026.s4.ajqmgabb.common.model.ai.GameState;
import fr.sae2026.s4.ajqmgabb.common.model.entity.*;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.*;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.network.UdpGameBroadcaster;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import java.util.Random;

/**
 * Dedicated game-loop thread for a single match.
 * <p>
 * Runs at a target rate of 60 ticks per second. Each tick:
 * <ol>
 *   <li>Computes and enqueues AI actions.</li>
 *   <li>Drains and applies all pending player inputs.</li>
 *   <li>Updates all entities (players, bombs, explosions).</li>
 *   <li>Broadcasts the full game state via TCP and optionally via UDP.</li>
 * </ol>
 * Inputs from {@link ClientHandler} threads are posted to a {@link java.util.concurrent.ConcurrentLinkedQueue}
 * and consumed exclusively inside the game-loop thread, avoiding any per-entity locking.
 */
public class GameSession extends Thread {

    // -----------------------------------------------------------------------
    // Input types — sealed so the compiler rejects unhandled variants in
    // switch expressions (no risk of silently ignoring a new action type).
    // -----------------------------------------------------------------------
    /**
     * Discriminated union of all actions a player (human or AI) can perform.
     * Using a sealed interface + records ensures exhaustive pattern-matching
     * in switch expressions without null checks.
     */
    public sealed interface PlayerInput permits PlayerInput.Move, PlayerInput.PlaceBomb {
        /** @return the ID of the player who triggered the action */
        int playerId();
        /** Directional movement input. */
        record Move(int playerId, Direction direction) implements PlayerInput {}
        /** Bomb placement request. */
        record PlaceBomb(int playerId)                implements PlayerInput {}
    }

    private static final long TICK_MS = 1_000L / 60; // ~16 ms

    private final Lobby                       lobby;
    private final Maze                        maze;
    private final List<Player>                players;
    private final List<AIPlayer>              aiPlayers;
    private final Map<Integer, ClientHandler> clientById;

    private final List<Bomb>      activeBombs      = new ArrayList<>();
    private final List<Explosion> activeExplosions = new ArrayList<>();
    private final ConcurrentLinkedQueue<PlayerInput> inputQueue = new ConcurrentLinkedQueue<>();
    private final Set<Integer>    reportedDeaths   = new HashSet<>();
    private final Map<Integer, String> aiNames;

    private static final long   POWERUP_SPAWN_INTERVAL_MS    = 20_000L;
    private static final long   POWERUP_FIRST_SPAWN_DELAY_MS = 30_000L;
    private static final Random RNG = new Random();

    private int  bombIdCounter = 0;
    private long frameNumber   = 0;
    private long gameStartMs   = 0; // set at the very first tick

    private final List<PowerUp> powerUps           = new ArrayList<>();
    private long                lastPowerUpSpawnMs  = 0L;
    private NuclearBomb         nuclearBomb         = null;

    private final UdpGameBroadcaster udpBroadcaster; // nullable — null = pas d'UDP

    /**
     * Convenience constructor — no AI players, no UDP broadcasting.
     *
     * @param lobby     the lobby that owns this session
     * @param maze      the generated maze for this match
     * @param players   list of human players
     * @param clientById mapping from player ID to its {@link ClientHandler}
     */
    public GameSession(Lobby lobby, Maze maze, List<Player> players,
                       Map<Integer, ClientHandler> clientById) {
        this(lobby, maze, players, clientById, List.of(), null);
    }

    /**
     * Convenience constructor — AI players included, no UDP broadcasting.
     *
     * @param lobby     the lobby that owns this session
     * @param maze      the generated maze for this match
     * @param players   all players (human + AI)
     * @param clientById mapping from human player ID to its {@link ClientHandler}
     * @param aiPlayers  AI-controlled players
     */
    public GameSession(Lobby lobby, Maze maze, List<Player> players,
                       Map<Integer, ClientHandler> clientById,
                       List<AIPlayer> aiPlayers) {
        this(lobby, maze, players, clientById, aiPlayers, null);
    }

    /**
     * Full constructor — AI players included and UDP position broadcasting enabled.
     *
     * @param lobby          the lobby that owns this session
     * @param maze           the generated maze for this match
     * @param players        all players (human + AI)
     * @param clientById     mapping from human player ID to its {@link ClientHandler}
     * @param aiPlayers      AI-controlled players (may be empty)
     * @param udpBroadcaster UDP broadcaster for position updates, or {@code null} to disable
     */
    public GameSession(Lobby lobby, Maze maze, List<Player> players,
                       Map<Integer, ClientHandler> clientById,
                       List<AIPlayer> aiPlayers,
                       UdpGameBroadcaster udpBroadcaster) {
        super("game-" + lobby.getId());
        setDaemon(true);
        this.lobby          = lobby;
        this.maze           = maze;
        this.players        = players;
        this.clientById     = clientById;
        this.aiPlayers      = aiPlayers;
        this.udpBroadcaster = udpBroadcaster;
        this.aiNames        = aiPlayers.stream()
                .collect(Collectors.toMap(
                        ai -> ai.getPlayer().getId(),
                        ai -> ai.getPlayer().getId() + "-IA"
                ));
    }




    // -----------------------------------------------------------------------
    // Public API (thread-safe) — called from ClientHandler threads
    // -----------------------------------------------------------------------

    /**
     * Enqueues a movement input for the next tick.
     * Safe to call from any thread; the queue is lock-free.
     *
     * @param playerId ID of the moving player
     * @param dir      requested direction
     */
    public void enqueueMove(int playerId, Direction dir) {
        inputQueue.offer(new PlayerInput.Move(playerId, dir));
    }

    /**
     * Enqueues a bomb-placement request for the next tick.
     * Safe to call from any thread; the queue is lock-free.
     *
     * @param playerId ID of the player placing the bomb
     */
    public void enqueueBombPlace(int playerId) {
        inputQueue.offer(new PlayerInput.PlaceBomb(playerId));
    }

    // -----------------------------------------------------------------------
    // Main loop
    // -----------------------------------------------------------------------

    /**
     * Runs the game loop at ~{@value #TICK_MS} ms per tick (≈60 fps).
     * <p>
     * Each iteration records the wall-clock start time, executes one tick, checks
     * for game-over, then sleeps only the remaining time so that the next tick fires
     * on schedule even if processing took a few milliseconds.
     * <p>
     * The loop exits when interrupted (external stop) or when {@link #isGameOver()}
     * returns {@code true}. Cleanup is always performed in {@link #endGame()}.
     */
    @Override
    public void run() {
        Logger.getInstance().info("Partie démarrée : « " + lobby.getName() + " »");
        try {
            while (!Thread.currentThread().isInterrupted()) {
                long start = System.currentTimeMillis();

                tick(start);

                if (isGameOver()) break;

                // Sleep only the remaining slice of the 16 ms budget to maintain 60 fps.
                // If processing took longer than TICK_MS the sleep is skipped entirely.
                long sleep = TICK_MS - (System.currentTimeMillis() - start);
                if (sleep > 0) Thread.sleep(sleep);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        endGame();
        Logger.getInstance().info("Partie terminée : « " + lobby.getName() + " »");
    }

    // -----------------------------------------------------------------------
    // Tick
    // -----------------------------------------------------------------------

    /**
     * Executes one simulation step.
     * Order matters: AI inputs must be computed before inputs are processed so
     * that AI and human actions are evaluated on the same frame.
     *
     * @param nowMs current wall-clock time in milliseconds
     */
    private void tick(long nowMs) {
        computeAiInputs();
        processInputs(nowMs);
        updatePlayers(nowMs);
        updateBombs(nowMs);
        updatePowerUps(nowMs);
        updateNuclearBomb(nowMs);
        // Remove explosions whose visual/damage window has elapsed
        activeExplosions.removeIf(e -> !e.isActive(nowMs));
        // TCP broadcast of the full game state (positions, HP, bomb timers)
        lobby.broadcast(buildGameStateMessage(nowMs));
        // UDP broadcast of player positions only (lower-latency path, optional)
        if (udpBroadcaster != null) udpBroadcaster.broadcast(frameNumber++, players);
    }

    /**
     * Drains the input queue and applies each action to the corresponding player.
     * Dead players' inputs are silently discarded.
     *
     * @param nowMs current wall-clock time (forwarded to {@link Player#placeBomb})
     */
    private void processInputs(long nowMs) {
        PlayerInput input;
        while ((input = inputQueue.poll()) != null) {
            Player p = findPlayer(input.playerId());
            if (p == null || !p.isAlive()) continue;
            switch (input) {
                case PlayerInput.Move m -> p.move(m.direction(), maze, activeBombs, players);
                case PlayerInput.PlaceBomb ignored -> {
                    Bomb bomb = p.placeBomb(nowMs);
                    // placeBomb returns null if the player has no available bomb slots
                    if (bomb != null) activeBombs.add(bomb);
                }
            }
        }
    }

    /**
     * Asks each AI strategy for its next action and pushes the result onto
     * the shared input queue so it is processed together with human inputs
     * during the same tick.
     * <p>
     * A fresh {@link GameState} snapshot is built once per tick and passed to all
     * AI players — they must not mutate it.
     */
    private void computeAiInputs() {
        if (aiPlayers.isEmpty()) return;
        GameState state = buildAiGameState();
        for (AIPlayer ai : aiPlayers) {
            Action action = ai.act(state);
            switch (action) {
                case MOVE_UP    -> inputQueue.offer(new PlayerInput.Move(ai.getPlayer().getId(), Direction.UP));
                case MOVE_DOWN  -> inputQueue.offer(new PlayerInput.Move(ai.getPlayer().getId(), Direction.DOWN));
                case MOVE_LEFT  -> inputQueue.offer(new PlayerInput.Move(ai.getPlayer().getId(), Direction.LEFT));
                case MOVE_RIGHT -> inputQueue.offer(new PlayerInput.Move(ai.getPlayer().getId(), Direction.RIGHT));
                case PLACE_BOMB -> inputQueue.offer(new PlayerInput.PlaceBomb(ai.getPlayer().getId()));
                case IDLE       -> {} // no action this tick
            }
        }
    }

    /**
     * Advances all player cooldowns/animations by one tick.
     *
     * @param nowMs current wall-clock time
     */
    private void updatePlayers(long nowMs) {
        for (Player p : players) p.update(nowMs);
    }

    private void updatePowerUps(long nowMs) {
        for (PowerUp pu : powerUps) {
            if (pu.isCollected()) continue;
            for (Player p : players) pu.tryCollect(p, nowMs);
        }
        powerUps.removeIf(PowerUp::isCollected);

        if (lastPowerUpSpawnMs == 0) {
            lastPowerUpSpawnMs = nowMs + POWERUP_FIRST_SPAWN_DELAY_MS - POWERUP_SPAWN_INTERVAL_MS;
            return;
        }
        if (nowMs - lastPowerUpSpawnMs >= POWERUP_SPAWN_INTERVAL_MS) {
            trySpawnOnePowerUp();
            lastPowerUpSpawnMs = nowMs;
        }
    }

    private void trySpawnOnePowerUp() {
        int maxActive = Math.max(1, Math.min(3, (maze.getWidth() * maze.getHeight()) / 100))
                        * PowerUpType.values().length;
        if (powerUps.size() >= maxActive) return;
        List<int[]> candidates = collectFreeCells();
        if (candidates.isEmpty()) return;
        int[] pos = candidates.get(RNG.nextInt(candidates.size()));
        PowerUpType type = PowerUpType.values()[RNG.nextInt(PowerUpType.values().length)];
        powerUps.add(new PowerUp(pos[0], pos[1], type));
    }

    private void updateNuclearBomb(long nowMs) {
        if (gameStartMs == 0) gameStartMs = nowMs;
        // Spawn the nuclear bomb at exactly 3 minutes, always at map centre
        if (nuclearBomb == null && nowMs - gameStartMs >= 180_000L) {
            nuclearBomb = NuclearBomb.spawnAtCenter(maze);
        }
        if (nuclearBomb == null || nuclearBomb.hasExploded()) return;
        nuclearBomb.tryActivate(players, nowMs);
        List<int[]> cells = nuclearBomb.update(nowMs, maze, players);
        if (cells != null) {
            int[] flat = new int[cells.size() * 2];
            for (int i = 0; i < cells.size(); i++) {
                flat[i * 2]     = cells.get(i)[0];
                flat[i * 2 + 1] = cells.get(i)[1];
            }
            lobby.broadcast(new NuclearExplodeMessage(flat));
            notifyNewDeaths();
        }
    }

    private List<int[]> collectFreeCells() {
        List<int[]> cells = new ArrayList<>();
        for (int x = 1; x < maze.getWidth() - 1; x++) {
            for (int y = 1; y < maze.getHeight() - 1; y++) {
                if (maze.getCell(x, y).getType() != CellType.FLOOR) continue;
                final int fx = x, fy = y;
                boolean occupied = players.stream()
                    .anyMatch(p -> p.isAlive() && p.getX() == fx && p.getY() == fy);
                if (occupied) continue;
                occupied = powerUps.stream()
                    .anyMatch(pu -> !pu.isCollected() && pu.getX() == fx && pu.getY() == fy);
                if (!occupied) cells.add(new int[]{fx, fy});
            }
        }
        return cells;
    }

    private void updateBombs(long nowMs) {
        List<Bomb> exploded = new ArrayList<>();
        for (Bomb bomb : activeBombs) {
            if (bomb.hasExploded()) { exploded.add(bomb); continue; }
            Explosion exp = bomb.update(nowMs, maze, players);
            if (exp != null) {
                activeExplosions.add(exp);
                notifyBombExplode(bombIdCounter++, exp);
                // Check for deaths caused by this explosion before moving on
                notifyNewDeaths();
                exploded.add(bomb);
            }
        }
        activeBombs.removeAll(exploded);
    }

    // -----------------------------------------------------------------------
    // Network notifications
    // -----------------------------------------------------------------------

    /**
     * Broadcasts a {@link BombExplodeMessage} for the given explosion.
     * <p>
     * Affected cells are stored as a flat {@code int[]} in interleaved (x, y) pairs:
     * {@code [x0, y0, x1, y1, ...]}, halving the number of array objects compared
     * to an array of {@code int[2]}.
     *
     * @param bombId monotonically increasing bomb identifier for the client
     * @param exp    the explosion whose affected cells will be serialised
     */
    private void notifyBombExplode(int bombId, Explosion exp) {
        List<int[]> cells = exp.getAffectedCells();
        // Flatten List<int[2]> → int[] with interleaved x/y values
        int[] flat = new int[cells.size() * 2];
        for (int i = 0; i < cells.size(); i++) {
            flat[i * 2]     = cells.get(i)[0];
            flat[i * 2 + 1] = cells.get(i)[1];
        }
        lobby.broadcast(new BombExplodeMessage(bombId, flat));
    }

    /**
     * Sends a {@link fr.sae2026.s4.ajqmgabb.common.network.PlayerDeathMessage} for every player
     * who just died and has not yet been reported.
     * <p>
     * {@code reportedDeaths} acts as a deduplication set: multiple explosions
     * in the same tick (or across adjacent ticks) cannot trigger duplicate death events.
     */
    private void notifyNewDeaths() {
        for (Player p : players) {
            // reportedDeaths.add returns false if the ID was already present
            if (!p.isAlive() && reportedDeaths.add(p.getId())) {
                Logger.getInstance().info("Joueur " + p.getId() + " éliminé");
                lobby.broadcast(new PlayerDeathMessage(p.getId()));
            }
        }
    }

    /**
     * Immediately sets a disconnected player's HP to 0 so the game loop treats them as dead.
     *
     * @param handler the handler of the disconnected client
     */
    public void killPlayer(ClientHandler handler) {
        players.stream()
                .filter(p -> p.getId() == handler.getClientId())
                .findFirst()
                .ifPresent(p -> p.setHp(0));
    }

    /**
     * Sends the {@link GameOverMessage}, resets the lobby to {@code WAITING},
     * and refreshes the lobby list for all clients in the main menu.
     * <p>
     * In case of a draw (no survivors), the winner ID is {@code -1}.
     */
    private void endGame() {
        Player winner = players.stream().filter(Player::isAlive).findFirst().orElse(null);
        int    id     = winner != null ? winner.getId()         : -1;
        String pseudo = winner != null ? clientPseudo(winner.getId()) : "Match nul";
        lobby.broadcast(new GameOverMessage(id, pseudo));
        Logger.getInstance().info("Vainqueur : " + pseudo);

        // Reset the lobby to WAITING and notify all out-of-lobby clients
        lobby.onGameEnd();
        if (!clientById.isEmpty()) {
            clientById.values().iterator().next().getServer().broadcastLobbyList();
        }
    }

    // -----------------------------------------------------------------------
    // Snapshot construction
    // -----------------------------------------------------------------------

    /**
     * Builds the full game state snapshot sent to every client each tick.
     * <p>
     * Bomb fuse remaining time is computed as:
     * {@code fuseDuration - (now - placedAt)}, clamped to zero so clients
     * never receive a negative countdown.
     *
     * @param nowMs current wall-clock time used to compute remaining fuse durations
     * @return the message containing all player and bomb states
     */
    private GameStateMessage buildGameStateMessage(long nowMs) {
        GameStateMessage.PlayerState[] pArr = new GameStateMessage.PlayerState[players.size()];
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            pArr[i] = new GameStateMessage.PlayerState(
                    p.getId(), p.getX(), p.getY(), p.getHp(), p.isAlive(),
                    p.getAvailableBombs(), p.isSpeedBoosted(), p.isInvincible());
        }
        GameStateMessage.BombState[] bArr = new GameStateMessage.BombState[activeBombs.size()];
        for (int i = 0; i < activeBombs.size(); i++) {
            Bomb b         = activeBombs.get(i);
            // Remaining fuse = total fuse - elapsed since placement (min 0)
            long remaining = b.getFuseDurationMs() - (nowMs - b.getPlacedAt());
            bArr[i] = new GameStateMessage.BombState(
                    i, b.getX(), b.getY(), Math.max(0, remaining));
        }
        GameStateMessage.PowerUpState[] puArr = powerUps.stream()
                .filter(pu -> !pu.isCollected())
                .map(pu -> new GameStateMessage.PowerUpState(pu.getX(), pu.getY(), pu.getType()))
                .toArray(GameStateMessage.PowerUpState[]::new);

        GameStateMessage.NuclearBombState nukeState = null;
        if (nuclearBomb != null && !nuclearBomb.hasExploded()) {
            nukeState = new GameStateMessage.NuclearBombState(
                    nuclearBomb.getX(), nuclearBomb.getY(),
                    nuclearBomb.isActivated(), nuclearBomb.getCountdownRemainingMs(nowMs));
        }
        return new GameStateMessage(pArr, bArr, puArr, nukeState);
    }

    // -----------------------------------------------------------------------
    // Utilities
    // -----------------------------------------------------------------------

    /**
     * Returns {@code true} when at most one player is still alive,
     * which is the standard Bomberman win condition.
     */
    private boolean isGameOver() {
        return players.stream().filter(Player::isAlive).count() <= 1;
    }

    /**
     * Linear search for a player by ID.
     * Player counts are small (≤4), so a linear scan is faster than a map lookup.
     *
     * @param id player ID to look up
     * @return the matching {@link Player}, or {@code null} if not found
     */
    private Player findPlayer(int id) {
        for (Player p : players) if (p.getId() == id) return p;
        return null;
    }

    /**
     * Resolves a player ID to a display name.
     * Checks human clients first, then the AI name map, then falls back to a generic label.
     *
     * @param playerId the player ID to resolve
     * @return the pseudo/name for log and game-over messages
     */
    private String clientPseudo(int playerId) {
        ClientHandler ch = clientById.get(playerId);
        if (ch != null) return ch.getPseudo();
        return aiNames.getOrDefault(playerId, "Joueur#" + playerId);
    }

    /**
     * Creates a read-only snapshot of the current game state for AI decision-making.
     * Called once per tick before inputs are processed.
     *
     * @return a {@link GameState} view of the current maze, players, and active bombs
     */
    private GameState buildAiGameState() {
        return new GameState(maze, players, activeBombs);
    }
}
