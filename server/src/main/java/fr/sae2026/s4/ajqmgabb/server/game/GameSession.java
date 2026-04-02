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

/**
 * Thread dédié à la boucle de jeu d'une partie.
 * Tourne à 60 ticks/seconde. Traite les inputs joueurs,
 * met à jour les entités (joueurs, bombes, explosions),
 * et diffuse l'état complet à chaque tick.
 */
public class GameSession extends Thread {

    // -----------------------------------------------------------------------
    // Types d'input (sealed pour éviter le null "code pour PLACE_BOMB")
    // -----------------------------------------------------------------------
    public sealed interface PlayerInput permits PlayerInput.Move, PlayerInput.PlaceBomb {
        int playerId();
        record Move(int playerId, Direction direction) implements PlayerInput {}
        record PlaceBomb(int playerId)                implements PlayerInput {}
    }

    private static final long TICK_MS = 1_000L / 60; // ~16 ms

    private static final long   POWERUP_SPAWN_INTERVAL_MS    = 15_000L;
    private static final long   POWERUP_FIRST_SPAWN_DELAY_MS = 10_000L;
    private static final Random RNG = new Random();

    private final Lobby                       lobby;
    private final Maze                        maze;
    private final List<Player>                players;
    private final List<AIPlayer>              aiPlayers;
    private final Map<Integer, ClientHandler> clientById;

    private final List<Bomb>      activeBombs      = new ArrayList<>();
    private final List<Explosion> activeExplosions = new ArrayList<>();
    private final List<PowerUp>   powerUps         = new ArrayList<>();
    private long lastPowerUpSpawnMs = 0;
    private NuclearBomb nuclearBomb = null;
    private final ConcurrentLinkedQueue<PlayerInput> inputQueue = new ConcurrentLinkedQueue<>();
    private final Set<Integer>    reportedDeaths   = new HashSet<>();
    private final Map<Integer, String> aiNames;

    private int  bombIdCounter = 0;
    private long frameNumber   = 0;
    private long gameStartMs   = 0; // set at the very first tick

    private final UdpGameBroadcaster udpBroadcaster; // nullable — null = pas d'UDP

    //Constructeur sans IA (sans UDP)
    public GameSession(Lobby lobby, Maze maze, List<Player> players,
                       Map<Integer, ClientHandler> clientById) {
        this(lobby, maze, players, clientById, List.of(), null);
    }

    //Constructeur avec IA (sans UDP)
    public GameSession(Lobby lobby, Maze maze, List<Player> players,
                       Map<Integer, ClientHandler> clientById,
                       List<AIPlayer> aiPlayers) {
        this(lobby, maze, players, clientById, aiPlayers, null);
    }

    //Constructeur principal (avec UDP)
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
    // API publique (thread-safe) — appelée depuis les ClientHandler threads
    // -----------------------------------------------------------------------

    /**
     * Tue immédiatement le joueur associé au ClientHandler donné.
     * Appelé quand un client se déconnecte en cours de partie.
     */
    public void killPlayer(ClientHandler handler) {
        clientById.entrySet().stream()
                .filter(e -> e.getValue() == handler)
                .findFirst()
                .ifPresent(e -> players.stream()
                        .filter(p -> p.getId() == e.getKey() && p.isAlive())
                        .findFirst()
                        .ifPresent(p -> p.setHp(0)));
    }



    public void enqueueMove(int playerId, Direction dir) {
        inputQueue.offer(new PlayerInput.Move(playerId, dir));
    }

    public void enqueueBombPlace(int playerId) {
        inputQueue.offer(new PlayerInput.PlaceBomb(playerId));
    }

    // -----------------------------------------------------------------------
    // Boucle principale
    // -----------------------------------------------------------------------

    @Override
    public void run() {
        Logger.getInstance().info("Partie démarrée : « " + lobby.getName() + " »");
        try {
            while (!Thread.currentThread().isInterrupted()) {
                long start = System.nanoTime() / 1_000_000;

                tick(start);

                if (isGameOver()) break;

                long sleep = TICK_MS - (System.nanoTime() / 1_000_000 - start);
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

    private void tick(long nowMs) {
        computeAiInputs();
        processInputs(nowMs);
        updatePlayers(nowMs);
        updateBombs(nowMs);
        updatePowerUps(nowMs);
        updateNuclearBomb(nowMs);
        activeExplosions.removeIf(e -> !e.isActive(nowMs));
        lobby.broadcast(buildGameStateMessage(nowMs));
        if (udpBroadcaster != null) udpBroadcaster.broadcast(frameNumber++, players);
    }

    private void processInputs(long nowMs) {
        PlayerInput input;
        while ((input = inputQueue.poll()) != null) {
            Player p = findPlayer(input.playerId());
            if (p == null || !p.isAlive()) continue;
            if (input instanceof PlayerInput.Move m) {
                p.move(m.direction(), maze, activeBombs, players);
            } else if (input instanceof PlayerInput.PlaceBomb) {
                Bomb bomb = p.placeBomb(nowMs);
                if (bomb != null) activeBombs.add(bomb);
            }
        }
    }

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
                case IDLE       -> {}
            }
        }
    }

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
                notifyNewDeaths();
                exploded.add(bomb);
            }
        }
        activeBombs.removeAll(exploded);
    }

    // -----------------------------------------------------------------------
    // Notifications réseau
    // -----------------------------------------------------------------------

    private void notifyBombExplode(int bombId, Explosion exp) {
        List<int[]> cells = exp.getAffectedCells();
        int[] flat = new int[cells.size() * 2];
        for (int i = 0; i < cells.size(); i++) {
            flat[i * 2]     = cells.get(i)[0];
            flat[i * 2 + 1] = cells.get(i)[1];
        }
        lobby.broadcast(new BombExplodeMessage(bombId, flat));
    }

    private void notifyNewDeaths() {
        for (Player p : players) {
            if (!p.isAlive() && reportedDeaths.add(p.getId())) {
                Logger.getInstance().info("Joueur " + p.getId() + " éliminé");
                lobby.broadcast(new PlayerDeathMessage(p.getId()));
            }
        }
    }

    private void endGame() {
        Player winner = players.stream().filter(Player::isAlive).findFirst().orElse(null);
        int    id     = winner != null ? winner.getId()             : -1;
        String pseudo = winner != null ? clientPseudo(winner.getId()) : "Match nul";
        lobby.broadcast(new GameOverMessage(id, pseudo));
        Logger.getInstance().info("Vainqueur : " + pseudo);

        // Délègue la remise à zéro et les diffusions à l'état InGameState
        lobby.onGameEnd();
    }

    // -----------------------------------------------------------------------
    // Construction du snapshot
    // -----------------------------------------------------------------------

    private GameStateMessage buildGameStateMessage(long nowMs) {
        GameStateMessage.PlayerState[] pArr = new GameStateMessage.PlayerState[players.size()];
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            pArr[i] = new GameStateMessage.PlayerState(
                    p.getId(), p.getX(), p.getY(), p.getHp(), p.isAlive(), p.getAvailableBombs(),
                    p.isSpeedBoosted(), p.isInvincible());
        }
        GameStateMessage.BombState[] bArr = new GameStateMessage.BombState[activeBombs.size()];
        for (int i = 0; i < activeBombs.size(); i++) {
            Bomb b = activeBombs.get(i);
            bArr[i] = new GameStateMessage.BombState(
                    i, b.getX(), b.getY(), Math.max(0, b.getFuseDurationMs() - (nowMs - b.getPlacedAt())));
        }
        GameStateMessage.PowerUpState[] puArr = powerUps.stream()
                .filter(pu -> !pu.isCollected())
                .map(pu -> new GameStateMessage.PowerUpState(pu.getX(), pu.getY(), pu.getType()))
                .toArray(GameStateMessage.PowerUpState[]::new);
        GameStateMessage.NuclearBombState nukeState = null;
        if (nuclearBomb != null && !nuclearBomb.hasExploded()) {
            nukeState = new GameStateMessage.NuclearBombState(
                    nuclearBomb.getX(), nuclearBomb.getY(),
                    nuclearBomb.isActivated(),
                    nuclearBomb.getCountdownRemainingMs(nowMs));
        }
        return new GameStateMessage(pArr, bArr, puArr, nukeState);
    }

    // -----------------------------------------------------------------------
    // Utilitaires
    // -----------------------------------------------------------------------

    private boolean isGameOver() {
        return players.stream().filter(Player::isAlive).count() <= 1;
    }

    private Player findPlayer(int id) {
        for (Player p : players) if (p.getId() == id) return p;
        return null;
    }

    private String clientPseudo(int playerId) {
        ClientHandler ch = clientById.get(playerId);
        if (ch != null) return ch.getPseudo();
        return aiNames.getOrDefault(playerId, "Joueur#" + playerId);
    }

    private GameState buildAiGameState() {
        return new GameState(maze, players, activeBombs);
    }
}
