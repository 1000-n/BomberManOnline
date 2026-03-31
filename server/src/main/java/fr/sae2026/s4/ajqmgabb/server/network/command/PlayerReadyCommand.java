package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AggressiveStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.MixedStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.SurvivalStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.factory.DFSMazeFactory;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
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
 * Commande PLAYER_READY : marque le joueur prêt.
 * Quand tous sont prêts (>= 2), génère la carte, crée la GameSession
 * et envoie GAME_INIT à chaque client avec un mécanisme d'ACK + timeout 10 s.
 */
public class PlayerReadyCommand implements MessageCommand {

    private static final int  MAZE_SIZE      = 13;
    private static final long ACK_TIMEOUT_MS = 10_000;

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null) return;

        boolean allReady = lobby.setReady(sender);
        lobby.broadcast(lobby.buildUpdateMessage());

        if (allReady) {
            Logger.getInstance().info("Tous prêts dans « " + lobby.getName() + " » — envoi GAME_INIT");
            lobby.setState(LobbyState.STARTING);
            sendGameInit(lobby);
        }
    }

    // IDs réservés aux IA — hors de la plage des IDs clients
    private static final int AI_ID_BASE = 1000;
    private static final String[] AI_NAMES      = {"IA-Agressive", "IA-Survie", "IA-Mixte"};

    private void sendGameInit(Lobby lobby) {
        List<ClientHandler> handlers = lobby.getPlayers();
        int totalPlayers = handlers.size() + lobby.getAiCount();
        Maze maze = new DFSMazeFactory().create(MAZE_SIZE, MAZE_SIZE, totalPlayers);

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

        // Ajouter les joueurs IA
        List<AIPlayer> aiPlayers = new ArrayList<>();
        GameInitMessage.PlayerInfo[] aiInfos = new GameInitMessage.PlayerInfo[lobby.getAiCount()];
        var strategies = List.of(new AggressiveStrategy(), new SurvivalStrategy(), new MixedStrategy());

        for (int i = 0; i < lobby.getAiCount(); i++) {
            int spawnIdx = handlers.size() + i;
            int spawnX   = spawnIdx < spawns.size() ? spawns.get(spawnIdx).getX() : 1;
            int spawnY   = spawnIdx < spawns.size() ? spawns.get(spawnIdx).getY() : 1;
            int aiId     = AI_ID_BASE + i;
            String name  = AI_NAMES[i % AI_NAMES.length];
            Player aiPlayer = new Player(aiId, spawnX, spawnY);
            players.add(aiPlayer);
            aiPlayers.add(new AIPlayer(strategies.get(i % strategies.size()), aiPlayer));
            aiInfos[i] = new GameInitMessage.PlayerInfo(aiId, name, spawnX, spawnY, Player.DEFAULT_MAX_HP);
        }

        // Fusionner infos humains + IA pour les envoyer aux clients
        GameInitMessage.PlayerInfo[] allInfos = Arrays.copyOf(infos, infos.length + aiInfos.length);
        System.arraycopy(aiInfos, 0, allInfos, infos.length, aiInfos.length);

        // Créer la session maintenant, la démarrer seulement après tous les ACK
        lobby.setGameSession(new GameSession(lobby, maze, players, clientById, aiPlayers));

        // Chaque client reçoit son propre localPlayerId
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
