package fr.sae2026.s4.ajqmgabb.client.game;

import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.common.model.ai.*;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;
import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.MazeFactory;
import fr.sae2026.s4.ajqmgabb.common.network.GameInitMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Fabrique de boucles de jeu.
 *
 * Centralise la construction des {@link OfflineGameLoop} et {@link OnlineGameLoop}
 * pour garder {@code App} hors de toute logique de création.
 */
public final class GameLoopFactory {

    private static final int    MAX_SCREEN_W = 1100;
    private static final java.util.Random RNG = new java.util.Random();

    private static final List<AIStrategy> ALL_STRATEGIES =
            List.of(new AggressiveStrategy(), new SurvivalStrategy(), new MixedStrategy());
    private static final int                 MAX_SCREEN_H  = 800;

    private GameLoopFactory() {}

    static int calcTileSize(int mazeW, int mazeH) {
        int t = Math.min(MAX_SCREEN_W / mazeW, (MAX_SCREEN_H - 120) / mazeH);
        if (t > 40) t = 40;
        if (t < 12) t = 12;
        return t;
    }

    // -----------------------------------------------------------------------
    // Création hors ligne
    // -----------------------------------------------------------------------

    public static OfflineGameLoop createOffline(int width, int height,
                                                int humanCount, int aiCount,
                                                String iaType, GenerationAlgorithm algo) {
        Maze maze = MazeFactory.createMaze(width, height, humanCount + aiCount, algo);
        var spawns = maze.getSpawnPoints();

        List<Player>   allPlayers = new ArrayList<>();
        List<AIPlayer> aiPlayers  = new ArrayList<>();

        // Joueur humain
        int sx = !spawns.isEmpty() ? spawns.get(0).getX() : 1;
        int sy = !spawns.isEmpty() ? spawns.get(0).getY() : 1;
        PlayerView human = new PlayerView(1, sx, sy, 0);
        allPlayers.add(human);

        // Joueurs IA
        for (int i = 0; i < aiCount; i++) {
            int si = i + 1;
            int ax = si < spawns.size() ? spawns.get(si).getX() : 1;
            int ay = si < spawns.size() ? spawns.get(si).getY() : 1;
            PlayerView aiView = new PlayerView(100 + i, ax, ay, i + 1);
            allPlayers.add(aiView);
            AIStrategy strategy = switch (iaType) {
                case "Kamikaze (Agressive)"  -> new AggressiveStrategy();
                case "Survivant (Défensive)" -> new SurvivalStrategy();
                case "Stratège (Équilibrée)" -> new MixedStrategy();
                default                      -> ALL_STRATEGIES.get(RNG.nextInt(ALL_STRATEGIES.size()));
            };
            aiPlayers.add(new AIPlayer(strategy, aiView));
        }

        return new OfflineGameLoop(maze, human, allPlayers, aiPlayers, calcTileSize(width, height));
    }

    // -----------------------------------------------------------------------
    // Création en ligne
    // -----------------------------------------------------------------------

    public static OnlineGameLoop createOnline(GameInitMessage msg) {
        int w = msg.getMazeWidth(), h = msg.getMazeHeight();
        Maze maze = new Maze(w, h);
        byte[] cells = msg.getCells();
        for (int x = 0; x < w; x++)
            for (int y = 0; y < h; y++)
                maze.getCell(x, y).setType(CellType.values()[cells[y * w + x] & 0xFF]);

        List<PlayerView> playerViews = new ArrayList<>();
        for (int i = 0; i < msg.getPlayers().length; i++) {
            GameInitMessage.PlayerInfo info = msg.getPlayers()[i];
            playerViews.add(new PlayerView(info.id(), info.x(), info.y(), i));
        }

        return new OnlineGameLoop(msg.getLocalPlayerId(), maze, playerViews, calcTileSize(w, h));
    }
}
