package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.common.model.ai.*;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.MazeFactory;
import fr.sae2026.s4.ajqmgabb.common.network.CountdownMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameInitMessage;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.*;

/**
 * État STARTING : compte à rebours en cours, envoi de GAME_INIT, collecte des ACK.
 *
 * Transitions :
 * - → {@link WaitingState} si un joueur se déprête ou se déconnecte.
 * - → {@link InGameState}  dès que tous les ACK sont reçus.
 */
public class StartingState extends LobbyState {

    private static final int      COUNTDOWN_SECS = 10;
    private static final long     ACK_TIMEOUT_MS = 10_000;
    private static final int      AI_ID_BASE     = 1000;
    private static final String[] AI_NAMES       = {"IA-Agressive", "IA-Survie", "IA-Mixte"};

    private volatile Thread countdownThread;

    public StartingState(Lobby lobby) {
        super(lobby);
    }

    // -----------------------------------------------------------------------
    // Entrée dans l'état
    // -----------------------------------------------------------------------

    @Override
    public void onEnter() {
        Logger.getInstance().info(
                "Tous prêts dans « " + lobby.getName() + " » — compte à rebours de " + COUNTDOWN_SECS + " s");
        startCountdown();
    }

    // -----------------------------------------------------------------------
    // Hooks
    // -----------------------------------------------------------------------

    /** Un joueur ne peut pas rejoindre pendant le countdown. */
    @Override
    public boolean onAddPlayer(ClientHandler player) { return false; }

    @Override
    public void onPlayerRemoved(ClientHandler player) {
        lobby.removeFromReady(player);
        lobby.removeFromAcked(player);
        interruptCountdown();
        Logger.getInstance().info("Joueur déconnecté pendant le countdown — annulation dans « " + lobby.getName() + " »");
        lobby.transitionTo(new WaitingState(lobby));
    }

    /** Le seul cas valide : un joueur se déprête → annulation du countdown. */
    @Override
    public boolean onToggleReady(ClientHandler player) {
        lobby.removeFromReady(player);
        interruptCountdown();
        Logger.getInstance().info(player.getPseudo() + " s'est déprêté — countdown annulé dans « " + lobby.getName() + " »");
        lobby.transitionTo(new WaitingState(lobby));
        return false;
    }

    @Override
    public void onAck(ClientHandler player) {
        Logger.getInstance().info("ACK reçu de " + player.getPseudo());
        lobby.addToAcked(player);
        if (lobby.allAcked()) {
            Logger.getInstance().info("Tous les ACK reçus — partie démarrée : « " + lobby.getName() + " »");
            lobby.transitionTo(new InGameState(lobby));
        }
    }

    // -----------------------------------------------------------------------
    // Countdown
    // -----------------------------------------------------------------------

    private void startCountdown() {
        Thread t = new Thread(() -> {
            try {
                for (int i = COUNTDOWN_SECS; i >= 1; i--) {
                    lobby.broadcast(new CountdownMessage(i));
                    Thread.sleep(1_000);
                }
                if (lobby.getState() instanceof StartingState) {
                    sendGameInit();
                    startAckTimeout();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Logger.getInstance().info("Compte à rebours interrompu — salon « " + lobby.getName() + " »");
            }
        }, "countdown-" + lobby.getId());
        t.setDaemon(true);
        countdownThread = t;
        t.start();
    }

    private void interruptCountdown() {
        Thread t = countdownThread;
        if (t != null) { t.interrupt(); countdownThread = null; }
    }

    // -----------------------------------------------------------------------
    // Initialisation de partie (anciennement PlayerReadyCommand.sendGameInit)
    // -----------------------------------------------------------------------

    private void sendGameInit() {
        List<ClientHandler> handlers     = lobby.getPlayers();
        int                 totalPlayers = handlers.size() + lobby.getAiCount();
        Maze maze = MazeFactory.createMaze(lobby.getWidth(), lobby.getHeight(), totalPlayers, lobby.getAlgorithm());

        // Sérialisation de la carte (row-major, 1 octet = ordinal CellType)
        byte[] cells = new byte[maze.getWidth() * maze.getHeight()];
        for (int x = 0; x < maze.getWidth(); x++)
            for (int y = 0; y < maze.getHeight(); y++)
                cells[y * maze.getWidth() + x] = (byte) maze.getCell(x, y).getType().ordinal();

        List<Cell> spawns = maze.getSpawnPoints();

        // Joueurs humains
        List<Player>                 players    = new ArrayList<>();
        Map<Integer, ClientHandler>  clientById = new HashMap<>();
        GameInitMessage.PlayerInfo[] infos      = new GameInitMessage.PlayerInfo[handlers.size()];

        for (int i = 0; i < handlers.size(); i++) {
            ClientHandler ch     = handlers.get(i);
            int           spawnX = i < spawns.size() ? spawns.get(i).getX() : 1;
            int           spawnY = i < spawns.size() ? spawns.get(i).getY() : 1;
            players.add(new Player(ch.getClientId(), spawnX, spawnY));
            clientById.put(ch.getClientId(), ch);
            infos[i] = new GameInitMessage.PlayerInfo(
                    ch.getClientId(), ch.getPseudo(), spawnX, spawnY, Player.DEFAULT_MAX_HP);
        }

        // IA
        List<AIPlayer>               aiPlayers = new ArrayList<>();
        GameInitMessage.PlayerInfo[] aiInfos   = new GameInitMessage.PlayerInfo[lobby.getAiCount()];
        var strategies = List.of(new AggressiveStrategy(), new SurvivalStrategy(), new MixedStrategy());

        for (int i = 0; i < lobby.getAiCount(); i++) {
            int spawnIdx = handlers.size() + i;
            int spawnX   = spawnIdx < spawns.size() ? spawns.get(spawnIdx).getX() : 1;
            int spawnY   = spawnIdx < spawns.size() ? spawns.get(spawnIdx).getY() : 1;
            int aiId     = AI_ID_BASE + i;
            Player aiPlayer = new Player(aiId, spawnX, spawnY);
            players.add(aiPlayer);
            aiPlayers.add(new AIPlayer(strategies.get(i % strategies.size()), aiPlayer));
            aiInfos[i] = new GameInitMessage.PlayerInfo(
                    aiId, AI_NAMES[i % AI_NAMES.length], spawnX, spawnY, Player.DEFAULT_MAX_HP);
        }

        GameInitMessage.PlayerInfo[] allInfos = Arrays.copyOf(infos, infos.length + aiInfos.length);
        System.arraycopy(aiInfos, 0, allInfos, infos.length, aiInfos.length);

        lobby.setGameSession(new GameSession(lobby, maze, players, clientById, aiPlayers,
                lobby.getServer().getUdpBroadcaster()));

        for (ClientHandler handler : handlers) {
            handler.send(new GameInitMessage(
                    handler.getClientId(), allInfos, maze.getWidth(), maze.getHeight(), cells));
        }
    }

    // -----------------------------------------------------------------------
    // Timeout ACK
    // -----------------------------------------------------------------------

    private void startAckTimeout() {
        Thread t = new Thread(() -> {
            try { Thread.sleep(ACK_TIMEOUT_MS); } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (lobby.getState() instanceof StartingState) {
                Logger.getInstance().error("ACK timeout — salon « " + lobby.getName() + " » remis en attente");
                lobby.transitionTo(new WaitingState(lobby));
            }
        }, "ack-timeout-" + lobby.getId());
        t.setDaemon(true);
        t.start();
    }

    @Override
    public String label() { return "STARTING"; }
}
