package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AggressiveStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.MixedStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.SurvivalStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;
import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.MazeFactory;
import fr.sae2026.s4.ajqmgabb.common.network.CountdownMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameInitMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyState;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType#PLAYER_READY} messages.
 * <p>
 * State machine for the match-start sequence:
 * <ol>
 *   <li>Toggles the sender's ready state in the lobby.</li>
 *   <li>If a player un-readies while the countdown is running, the countdown is cancelled.</li>
 *   <li>When all players are ready, a {@value #COUNTDOWN_SECS}-second countdown thread starts.</li>
 *   <li>After the countdown, {@link #sendGameInit} generates the maze, assigns spawns, and
 *       sends {@link GameInitMessage} to every human player.</li>
 *   <li>A parallel ACK-timeout thread resets the lobby if not all ACKs arrive within
 *       {@value #ACK_TIMEOUT_MS} ms (handles slow/dropped clients).</li>
 * </ol>
 */
public class PlayerReadyCommand implements MessageCommand {

    /** Duration of the pre-game countdown in seconds. */
    private static final int  COUNTDOWN_SECS  = 10;
    /** Maximum time to wait for all GAME_INIT_ACK messages before resetting the lobby. */
    private static final long ACK_TIMEOUT_MS  = 10_000;

    /** AI player IDs start at this offset to avoid collision with human client IDs (1-999). */
    private static final int      AI_ID_BASE = 1000;
    /** Display names shown to human players for each AI slot. */
    private static final String[] AI_NAMES   = {"IA-Agressive", "IA-Survie", "IA-Mixte"};

    // TODO: make the generation algorithm dynamically configurable (lobby setting)
    private static final GenerationAlgorithm ALGO = GenerationAlgorithm.DFS;

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null) return;

        // Ignore ready-toggle while a game is already running
        if (lobby.getState() == LobbyState.IN_GAME) return;

        boolean nowReady = lobby.toggleReady(sender);

        if (!nowReady && lobby.getState() == LobbyState.STARTING) {
            // Player un-readied during countdown → cancel it
            Logger.getInstance().info(
                sender.getPseudo() + " s'est déprêté — compte à rebours annulé dans « " + lobby.getName() + " »");
            lobby.cancelCountdown(); // interrupts the countdown thread + broadcasts LobbyUpdate
            return;
        }

        lobby.broadcast(lobby.buildUpdateMessage());

        if (nowReady && lobby.getState() == LobbyState.WAITING && lobby.allReady()) {
            lobby.setState(LobbyState.STARTING);
            Logger.getInstance().info(
                "Tous prêts dans « " + lobby.getName() + " » — compte à rebours de " + COUNTDOWN_SECS + " s");
            startCountdown(lobby, sender.getServer());
        }
    }

    /**
     * Starts a daemon countdown thread that ticks once per second, broadcasting
     * {@link CountdownMessage} values from {@value #COUNTDOWN_SECS} down to 1.
     * <p>
     * The final state check ({@code lobby.getState() == STARTING}) guards against the
     * edge case where a player disconnects in the last millisecond of the countdown.
     *
     * @param lobby  the lobby to count down
     * @param server the server instance (needed to call {@link #sendGameInit})
     */
    private void startCountdown(Lobby lobby, fr.sae2026.s4.ajqmgabb.server.network.BombermanServer server) {
        Thread t = new Thread(() -> {
            try {
                for (int i = COUNTDOWN_SECS; i >= 1; i--) {
                    lobby.broadcast(new CountdownMessage(i));
                    Thread.sleep(1000);
                }
                // Last-chance guard: a disconnect could have occurred during the final sleep
                if (lobby.getState() == LobbyState.STARTING) {
                    Logger.getInstance().info("Lancement de la partie dans « " + lobby.getName() + " »");
                    sendGameInit(lobby, server);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Logger.getInstance().info(
                    "Compte à rebours interrompu — salon « " + lobby.getName() + " »");
            }
        }, "countdown-" + lobby.getId());
        t.setDaemon(true);
        lobby.setCountdownThread(t);
        t.start();
    }

    /**
     * Generates the maze and sends individual {@link GameInitMessage} packets to each human player.
     * <p>
     * Algorithm overview:
     * <ol>
     *   <li>Generate the maze with enough spawn points for all players (human + AI).</li>
     *   <li>Serialise the maze cells as a flat row-major {@code byte[]} where each byte is
     *       the {@code ordinal()} of the {@code CellType} enum — compact and protocol-agnostic.</li>
     *   <li>Assign human players to the first N spawn points, AI bots to the remaining ones.
     *       Falls back to tile (1,1) if there are fewer spawn points than players.</li>
     *   <li>Merge human and AI {@link GameInitMessage.PlayerInfo} arrays with
     *       {@link Arrays#copyOf} + {@link System#arraycopy} (avoids a third List allocation).</li>
     *   <li>Create the {@link GameSession} (not started yet — started in {@link GameInitAckCommand}).</li>
     *   <li>Send each human its personalised {@link GameInitMessage} (which includes its own ID).</li>
     *   <li>Start the ACK timeout watchdog via {@link #startAckTimeout}.</li>
     * </ol>
     *
     * @param lobby  the lobby whose players will receive the init message
     * @param server the server instance (provides the {@link fr.sae2026.s4.ajqmgabb.server.network.UdpGameBroadcaster})
     */
    private void sendGameInit(Lobby lobby, fr.sae2026.s4.ajqmgabb.server.network.BombermanServer server) {
        List<ClientHandler> handlers     = lobby.getPlayers();
        int                 totalPlayers = handlers.size() + lobby.getAiCount();
        Maze maze = MazeFactory.createMaze(lobby.getWidth(), lobby.getHeight(), totalPlayers, ALGO);

        // Serialise the cell grid as a flat byte[] in row-major order.
        // Index formula: y * width + x  (x varies fast inside the inner loop)
        byte[] cells = new byte[maze.getWidth() * maze.getHeight()];
        for (int x = 0; x < maze.getWidth(); x++)
            for (int y = 0; y < maze.getHeight(); y++)
                cells[y * maze.getWidth() + x] = (byte) maze.getCell(x, y).getType().ordinal();

        List<Cell> spawns = maze.getSpawnPoints();

        // Build Player instances and the clientId→handler map for the game session
        List<Player>                players    = new ArrayList<>();
        Map<Integer, ClientHandler> clientById = new HashMap<>();
        GameInitMessage.PlayerInfo[] infos     = new GameInitMessage.PlayerInfo[handlers.size()];

        for (int i = 0; i < handlers.size(); i++) {
            ClientHandler ch     = handlers.get(i);
            int           spawnX = i < spawns.size() ? spawns.get(i).getX() : 1;
            int           spawnY = i < spawns.size() ? spawns.get(i).getY() : 1;
            players.add(new Player(ch.getClientId(), spawnX, spawnY));
            clientById.put(ch.getClientId(), ch);
            infos[i] = new GameInitMessage.PlayerInfo(
                    ch.getClientId(), ch.getPseudo(), spawnX, spawnY, Player.DEFAULT_MAX_HP);
        }

        // AI bots (offline mode only — aiCount == 0 in online multiplayer)
        List<AIPlayer> aiPlayers = new ArrayList<>();
        GameInitMessage.PlayerInfo[] aiInfos = new GameInitMessage.PlayerInfo[lobby.getAiCount()];
        var strategies = List.of(new AggressiveStrategy(), new SurvivalStrategy(), new MixedStrategy());

        for (int i = 0; i < lobby.getAiCount(); i++) {
            // AI spawns continue where human spawns left off
            int spawnIdx = handlers.size() + i;
            int spawnX   = spawnIdx < spawns.size() ? spawns.get(spawnIdx).getX() : 1;
            int spawnY   = spawnIdx < spawns.size() ? spawns.get(spawnIdx).getY() : 1;
            int aiId     = AI_ID_BASE + i; // kept above 999 to avoid overlap with human IDs
            Player aiPlayer = new Player(aiId, spawnX, spawnY);
            players.add(aiPlayer);
            aiPlayers.add(new AIPlayer(strategies.get(i % strategies.size()), aiPlayer));
            aiInfos[i] = new GameInitMessage.PlayerInfo(
                    aiId, AI_NAMES[i % AI_NAMES.length], spawnX, spawnY, Player.DEFAULT_MAX_HP);
        }

        // Merge human + AI infos into a single array without a third ArrayList allocation
        GameInitMessage.PlayerInfo[] allInfos = Arrays.copyOf(infos, infos.length + aiInfos.length);
        System.arraycopy(aiInfos, 0, allInfos, infos.length, aiInfos.length);

        // Create the session now but do NOT start it — it will be started by GameInitAckCommand
        lobby.setGameSession(new GameSession(lobby, maze, players, clientById, aiPlayers,
                server.getUdpBroadcaster()));

        // Each client receives its own personalised init message (includes its player ID)
        for (ClientHandler handler : handlers) {
            handler.send(new GameInitMessage(
                    handler.getClientId(), allInfos, maze.getWidth(), maze.getHeight(), cells));
        }

        startAckTimeout(lobby);
    }

    /**
     * Launches a watchdog thread that resets the lobby to {@link LobbyState#WAITING}
     * if not all clients acknowledge the game-init within {@value #ACK_TIMEOUT_MS} ms.
     * <p>
     * The thread exits silently (via {@link InterruptedException}) if the lobby
     * transitions out of {@code STARTING} before the timeout fires (happy path).
     *
     * @param lobby the lobby to protect
     */
    private void startAckTimeout(Lobby lobby) {
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(ACK_TIMEOUT_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            // Only reset if we are still waiting for ACKs (not already IN_GAME)
            if (lobby.getState() == LobbyState.STARTING) {
                Logger.getInstance().error(
                        "ACK timeout — salon « " + lobby.getName() + " » remis en attente");
                lobby.setState(LobbyState.WAITING);
            }
        }, "ack-timeout-" + lobby.getId());
        t.setDaemon(true);
        t.start();
    }
}
