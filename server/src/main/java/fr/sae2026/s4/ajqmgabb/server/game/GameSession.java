package fr.sae2026.s4.ajqmgabb.server.game;

import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.Action;
import fr.sae2026.s4.ajqmgabb.common.model.ai.GameState;
import fr.sae2026.s4.ajqmgabb.common.model.entity.*;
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

    private int  bombIdCounter = 0;
    private long frameNumber   = 0;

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
                long start = System.currentTimeMillis();

                tick(start);

                if (isGameOver()) break;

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

    private void tick(long nowMs) {
        computeAiInputs();
        processInputs(nowMs);
        updatePlayers(nowMs);
        updateBombs(nowMs);
        activeExplosions.removeIf(e -> !e.isActive(nowMs));
        lobby.broadcast(buildGameStateMessage(nowMs));
        if (udpBroadcaster != null) udpBroadcaster.broadcast(frameNumber++, players);
    }

    private void processInputs(long nowMs) {
        PlayerInput input;
        while ((input = inputQueue.poll()) != null) {
            Player p = findPlayer(input.playerId());
            if (p == null || !p.isAlive()) continue;
            switch (input) {
                case PlayerInput.Move m -> p.move(m.direction(), maze, activeBombs, players);
                case PlayerInput.PlaceBomb ignored -> {
                    Bomb bomb = p.placeBomb(nowMs);
                    if (bomb != null) activeBombs.add(bomb);
                }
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
        int    id     = winner != null ? winner.getId()         : -1;
        String pseudo = winner != null ? clientPseudo(winner.getId()) : "Match nul";
        lobby.broadcast(new GameOverMessage(id, pseudo));
        Logger.getInstance().info("Vainqueur : " + pseudo);

        // Remet le salon en WAITING et notifie les membres + tous les clients hors-lobby
        lobby.resetAfterGame();
        if (!clientById.isEmpty()) {
            clientById.values().iterator().next().getServer().broadcastLobbyList();
        }
    }

    // -----------------------------------------------------------------------
    // Construction du snapshot
    // -----------------------------------------------------------------------

    private GameStateMessage buildGameStateMessage(long nowMs) {
        GameStateMessage.PlayerState[] pArr = new GameStateMessage.PlayerState[players.size()];
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            pArr[i] = new GameStateMessage.PlayerState(
                    p.getId(), p.getX(), p.getY(), p.getHp(), p.isAlive(), p.getAvailableBombs());
        }
        GameStateMessage.BombState[] bArr = new GameStateMessage.BombState[activeBombs.size()];
        for (int i = 0; i < activeBombs.size(); i++) {
            Bomb b       = activeBombs.get(i);
            long remaining = b.getFuseDurationMs() - (nowMs - b.getPlacedAt());
            bArr[i] = new GameStateMessage.BombState(
                    i, b.getX(), b.getY(), Math.max(0, remaining));
        }
        return new GameStateMessage(pArr, bArr);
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
