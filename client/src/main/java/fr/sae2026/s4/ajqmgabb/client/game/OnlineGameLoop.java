package fr.sae2026.s4.ajqmgabb.client.game;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.audio.AudioManager;
import fr.sae2026.s4.ajqmgabb.client.controllers.GameController;
import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.render.GameRenderer;
import fr.sae2026.s4.ajqmgabb.client.ui.AudioBar;
import fr.sae2026.s4.ajqmgabb.client.ui.ChatOverlay;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.entity.PowerUp;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.BombPlaceMessage;
import fr.sae2026.s4.ajqmgabb.common.network.ChatMessage;
import fr.sae2026.s4.ajqmgabb.common.network.PlayerMoveMessage;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of the GameLoop for online multiplayer matches.
 * <p>
 * This class operates strictly as a "Thin Client". Unlike the offline mode, this loop
 * contains ZERO game physics or logic (no collision detection, no damage calculation).
 * Its primary responsibilities are:
 * <ul>
 * <li>Capturing local user inputs and sending them to the authoritative server.</li>
 * <li>Maintaining the visual state of the game based on the data received by the {@link GameController}.</li>
 * <li>Rendering the current frame to the screen.</li>
 * </ul>
 */
public class OnlineGameLoop extends GameLoop {

    private final int                 localPlayerId;
    private final Maze                maze;
    private final List<PlayerView>    playerViews;

    // Shared state collections that are populated by the GameController and read by the GameRenderer
    private final List<BombView>      bombs      = new ArrayList<>();
    private final List<ExplosionView> explosions = new ArrayList<>();
    private final List<PowerUp>       powerUps   = new ArrayList<>();

    private final GameRenderer        renderer;
    private final Canvas              canvas;
    private final InputHandler        input      = new InputHandler();

    private PlayerView     localPlayer;
    private GameController gameController;

    /** * The integrated chat interface. It is defined here so it can intercept
     * keyboard inputs when the user is typing, preventing accidental game movements.
     */
    private final ChatOverlay chatOverlay = new ChatOverlay(
            msg -> NetworkManager.getInstance().send(new ChatMessage("", msg)));

    /**
     * Constructs the online game loop.
     *
     * @param localPlayerId The network ID assigned to this client by the server.
     * @param maze          The static maze structure initialized from the server's byte array.
     * @param playerViews   The list of visual representations for all connected players.
     * @param tileSize      The dynamically calculated pixel size for the grid.
     */
    OnlineGameLoop(int localPlayerId, Maze maze, List<PlayerView> playerViews, int tileSize) {
        this.localPlayerId = localPlayerId;
        this.maze          = maze;
        this.playerViews   = playerViews;

        this.renderer      = new GameRenderer(maze, tileSize);
        this.renderer.setLocalPlayerId(localPlayerId); // Allows the renderer to highlight the local player

        this.canvas        = new Canvas(renderer.canvasWidth(), renderer.canvasHeight());

        // Find and store a direct reference to the local player for input validation
        this.localPlayer   = playerViews.stream()
                .filter(p -> p.getId() == localPlayerId)
                .findFirst().orElse(null);
    }

    /**
     * Constructs the JavaFX scene layout.
     * The game canvas is placed in a StackPane, and the Chat overlay and Audio bar
     * are stacked vertically. The window is automatically resized to fit the network map.
     */
    @Override
    protected void buildScene() {
        StackPane gameArea = new StackPane(canvas);
        // The chat is integrated into the layout between the game area and the volume control
        App.setSceneRoot(new VBox(gameArea, chatOverlay, AudioBar.build()));
        App.resizeStage(renderer.canvasWidth(), renderer.canvasHeight() + 44 + 32);
        App.getMainStage().setTitle("Bomberman — En ligne");
        AudioManager.getInstance().play();
    }

    /**
     * Initializes input capturing and network observers.
     * It connects the internal {@link GameController} to the {@link NetworkManager}
     * so it can start receiving TCP state updates and UDP position packets.
     */
    @Override
    protected void setupInput() {
        // CRITICAL ORDER: The chat must be attached to the scene BEFORE the game input handler.
        // This ensures the chat's event filters catch keystrokes first when the text field is focused.
        chatOverlay.attachToScene(App.getScene());
        input.attach(App.getScene());

        gameController = new GameController(localPlayerId, playerViews, bombs, explosions, maze, powerUps);

        // Define the callback to trigger the victory music and visual effects if the local player wins
        gameController.setOnWin(() -> {
            renderer.setWon(true);
            AudioManager.getInstance().playWin();
        });

        // Register this client to listen for incoming server data
        NetworkManager.getInstance().addObserver(gameController);
        NetworkManager.getInstance().addObserver(chatOverlay);
        NetworkManager.getInstance().addUdpObserver(gameController);
        NetworkManager.getInstance().startUdp(localPlayerId);
    }

    /**
     * The core heartbeat of the online game, executed by the JavaFX AnimationTimer.
     * It polls local inputs, sends them to the server, applies visual interpolations,
     * and triggers the renderer.
     */
    @Override
    protected void onTick(long now, long nowMs) {
        // Only process movement and bomb drops if the player is alive AND not typing in the chat
        if (localPlayer != null && localPlayer.isAlive() && !chatOverlay.isActive()) {

            // Adjust local movement cooldown based on the server-confirmed speed boost state
            input.setSpeedMode(localPlayer.isSpeedBoosted());

            Direction dir = input.pollMove(now);
            if (dir != null) {
                NetworkManager.getInstance().send(new PlayerMoveMessage(dir));
            }

            if (input.pollBomb(now)) {
                NetworkManager.getInstance().send(new BombPlaceMessage());
                // Play local sound effect instantly for better game feel (client-side prediction)
                AudioManager.getInstance().playExplosion();
            }
        }

        // Purge visual explosions that have exceeded their lifespan.
        // Using the same 'nowMs' as the renderer guarantees perfect visual consistency.
        explosions.removeIf(exp -> !exp.isActive(nowMs));

        // Smoothly interpolate the visual positions of all players toward their true server coordinates
        for (PlayerView pv : playerViews) {
            pv.update(nowMs);
        }

        // Render the current synchronized state to the screen
        List<Player> allForRender = new ArrayList<>(playerViews);
        renderer.render(canvas.getGraphicsContext2D(), maze, allForRender,
                bombs, explosions, powerUps, gameController.getNuclearBomb(), nowMs);
    }

    /**
     * Gracefully tears down the online session.
     * Removes all event filters from the scene and actively unregisters all observers
     * from the NetworkManager to prevent memory leaks and ghost packets interfering
     * with future game sessions.
     */
    @Override
    protected void cleanup() {
        chatOverlay.detachFromScene(App.getScene());
        input.detach(App.getScene());

        if (gameController != null) {
            NetworkManager.getInstance().removeObserver(gameController);
            NetworkManager.getInstance().removeUdpObserver(gameController);
            gameController = null;
        }

        NetworkManager.getInstance().removeObserver(chatOverlay);
        NetworkManager.getInstance().stopUdp();
    }
}