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
 * Commande PLAYER_READY : bascule l'état prêt/pas prêt du joueur.
 *
 * Quand tous les joueurs sont prêts, un compte à rebours de 10 secondes démarre.
 * Si un joueur se déprête pendant le compte à rebours, celui-ci est annulé.
 * À la fin du compte à rebours, la partie se lance avec uniquement les joueurs
 * humains du salon (pas de bots en mode en ligne).
 */
public class PlayerReadyCommand implements MessageCommand {

    private static final int  COUNTDOWN_SECS  = 10;
    private static final long ACK_TIMEOUT_MS  = 10_000;

    private static final int      AI_ID_BASE = 1000;
    private static final String[] AI_NAMES   = {"IA-Agressive", "IA-Survie", "IA-Mixte"};

    //placeholder choix de l'algo, choix a rendre dynamique
    private static final GenerationAlgorithm ALGO = GenerationAlgorithm.DFS;

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null) return;

        // Impossible de changer d'état quand la partie est déjà en cours
        if (lobby.getState() == LobbyState.IN_GAME) return;

        boolean nowReady = lobby.toggleReady(sender);

        if (!nowReady && lobby.getState() == LobbyState.STARTING) {
            // Joueur se déprête pendant le countdown → annulation
            Logger.getInstance().info(
                sender.getPseudo() + " s'est déprêté — compte à rebours annulé dans « " + lobby.getName() + " »");
            lobby.cancelCountdown(); // interrompt le thread + broadcast LobbyUpdate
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

    private void startCountdown(Lobby lobby, fr.sae2026.s4.ajqmgabb.server.network.BombermanServer server) {
        Thread t = new Thread(() -> {
            try {
                for (int i = COUNTDOWN_SECS; i >= 1; i--) {
                    lobby.broadcast(new CountdownMessage(i));
                    Thread.sleep(1000);
                }
                // Vérification de dernière chance (déconnexion en toute fin de countdown)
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

    private void sendGameInit(Lobby lobby, fr.sae2026.s4.ajqmgabb.server.network.BombermanServer server) {
        List<ClientHandler> handlers    = lobby.getPlayers();
        int                 totalPlayers = handlers.size() + lobby.getAiCount();
        Maze maze = MazeFactory.createMaze(lobby.getWidth(), lobby.getHeight(), totalPlayers, ALGO);

        // Sérialisation de la carte (row-major, 1 octet = ordinal CellType)
        byte[] cells = new byte[maze.getWidth() * maze.getHeight()];
        for (int x = 0; x < maze.getWidth(); x++)
            for (int y = 0; y < maze.getHeight(); y++)
                cells[y * maze.getWidth() + x] = (byte) maze.getCell(x, y).getType().ordinal();

        List<Cell> spawns = maze.getSpawnPoints();

        // Construire les Player serveur + la map clientId→handler pour la session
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

        // Bots uniquement en mode hors ligne (aiCount > 0)
        List<AIPlayer> aiPlayers = new ArrayList<>();
        GameInitMessage.PlayerInfo[] aiInfos = new GameInitMessage.PlayerInfo[lobby.getAiCount()];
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
                server.getUdpBroadcaster()));

        for (ClientHandler handler : handlers) {
            handler.send(new GameInitMessage(
                    handler.getClientId(), allInfos, maze.getWidth(), maze.getHeight(), cells));
        }

        startAckTimeout(lobby);
    }

    private void startAckTimeout(Lobby lobby) {
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(ACK_TIMEOUT_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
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
