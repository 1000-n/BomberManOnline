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
 * A utility Factory class responsible for constructing the main game loops.
 * <p>
 * By centralizing the creation logic for both {@link OfflineGameLoop} and {@link OnlineGameLoop},
 * this class implements the <b>Factory Pattern</b>. It keeps the main {@code App} class clean
 * and delegates the complex setup tasks (like procedural generation for offline mode,
 * or byte-array deserialization for online mode) to a single, dedicated location.
 */
public final class GameLoopFactory {

    private static final int    MAX_SCREEN_W = 1100;
    private static final int    MAX_SCREEN_H = 800; // Adjusted layout to group constants together
    private static final java.util.Random RNG = new java.util.Random();

    /** A shared pool of all available AI strategies, used for random selection. */
    private static final List<AIStrategy> ALL_STRATEGIES =
            List.of(new AggressiveStrategy(), new SurvivalStrategy(), new MixedStrategy());

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class containing only static methods.
     */
    private GameLoopFactory() {}

    /**
     * Dynamically calculates the optimal pixel size for a single grid tile.
     * This ensures that no matter how large the custom maze is, it will scale down to fit
     * perfectly within the application's maximum screen boundaries. It also applies hard
     * limits (12px min, 40px max) to prevent the graphics from becoming unreadable or absurdly huge.
     *
     * @param mazeW The width of the maze in logical grid cells.
     * @param mazeH The height of the maze in logical grid cells.
     * @return The calculated size of a single tile in pixels.
     */
    static int calcTileSize(int mazeW, int mazeH) {
        int t = Math.min(MAX_SCREEN_W / mazeW, (MAX_SCREEN_H - 120) / mazeH);

        if (t > 40) t = 40;
        if (t < 12) t = 12;
        return t;
    }


    /**
     * Constructs a complete, self-contained offline game session.
     * This method handles the procedural generation of the maze using the selected algorithm,
     * extracts valid spawn points, and initializes both the human player and the AI opponents
     * with their respective behavioral strategies.
     *
     * @param width      The width of the maze.
     * @param height     The height of the maze.
     * @param humanCount The number of human players (usually 1 for offline).
     * @param aiCount    The number of AI-controlled enemies.
     * @param iaType     The string identifier of the chosen AI behavior profile.
     * @param algo       The procedural generation algorithm to use for the maze.
     * @return A fully initialized {@link OfflineGameLoop} ready to be started.
     */
    public static OfflineGameLoop createOffline(int width, int height,
                                                int humanCount, int aiCount,
                                                String iaType, GenerationAlgorithm algo) {
        Maze maze = MazeFactory.createMaze(width, height, humanCount + aiCount, algo);
        var spawns = maze.getSpawnPoints();

        List<Player>   allPlayers = new ArrayList<>();
        List<AIPlayer> aiPlayers  = new ArrayList<>();

        int sx = !spawns.isEmpty() ? spawns.get(0).getX() : 1;
        int sy = !spawns.isEmpty() ? spawns.get(0).getY() : 1;
        PlayerView human = new PlayerView(1, sx, sy, 0);
        allPlayers.add(human);

        for (int i = 0; i < aiCount; i++) {
            int si = i + 1; // Start from index 1 since index 0 is taken by the human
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

    /**
     * Constructs an online game session based on the initialization data received from the server.
     * In an online context, the client does NOT generate the map. Instead, this method
     * deserializes the flat byte array sent by the server into a fully usable 2D {@link Maze} object.
     * It also spawns the "Thin Client" visual representations of all network players.
     *
     * @param msg The initialization message dispatched by the server containing the map and player data.
     * @return A fully initialized {@link OnlineGameLoop} ready to render the server's state.
     */
    public static OnlineGameLoop createOnline(GameInitMessage msg) {
        int w = msg.getMazeWidth(), h = msg.getMazeHeight();
        Maze maze = new Maze(w, h);
        byte[] cells = msg.getCells();
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                maze.getCell(x, y).setType(CellType.values()[cells[y * w + x] & 0xFF]);
            }
        }

        List<PlayerView> playerViews = new ArrayList<>();
        for (int i = 0; i < msg.getPlayers().length; i++) {
            GameInitMessage.PlayerInfo info = msg.getPlayers()[i];
            playerViews.add(new PlayerView(info.id(), info.x(), info.y(), i));
        }

        return new OnlineGameLoop(msg.getLocalPlayerId(), maze, playerViews, calcTileSize(w, h));
    }
}