package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.model.factory.DFSMazeFactory;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.GameInitMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyState;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.List;

/**
 * Commande PLAYER_READY : marque le joueur prêt.
 * Quand tous sont prêts (>= 2), génère la carte et envoie GAME_INIT
 * à chaque client avec un mécanisme d'ACK + timeout 10 s.
 */
public class PlayerReadyCommand implements MessageCommand {

    private static final int  MAZE_SIZE       = 13;
    private static final long ACK_TIMEOUT_MS  = 10_000;
    private static final int  DEFAULT_HP      = 3;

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

    private void sendGameInit(Lobby lobby) {
        Maze             maze    = new DFSMazeFactory().create(MAZE_SIZE, MAZE_SIZE, 4);
        List<ClientHandler> players = lobby.getPlayers();

        // Sérialisation de la carte (row-major, 1 octet = ordinal CellType)
        byte[] cells = new byte[maze.getWidth() * maze.getHeight()];
        for (int x = 0; x < maze.getWidth(); x++) {
            for (int y = 0; y < maze.getHeight(); y++) {
                cells[y * maze.getWidth() + x] = (byte) maze.getCell(x, y).getType().ordinal();
            }
        }

        List<Cell> spawns = maze.getSpawnPoints();

        GameInitMessage.PlayerInfo[] infos = new GameInitMessage.PlayerInfo[players.size()];
        for (int i = 0; i < players.size(); i++) {
            ClientHandler ch     = players.get(i);
            int           spawnX = i < spawns.size() ? spawns.get(i).getX() : 1;
            int           spawnY = i < spawns.size() ? spawns.get(i).getY() : 1;
            infos[i] = new GameInitMessage.PlayerInfo(ch.getClientId(), ch.getPseudo(), spawnX, spawnY, DEFAULT_HP);
        }

        // Message personnalisé : chaque client reçoit son propre localPlayerId
        for (ClientHandler player : players) {
            player.send(new GameInitMessage(player.getClientId(), infos,
                    maze.getWidth(), maze.getHeight(), cells));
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
