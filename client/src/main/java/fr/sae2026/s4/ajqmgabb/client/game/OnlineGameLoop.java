package fr.sae2026.s4.ajqmgabb.client.game;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.audio.AudioManager;
import fr.sae2026.s4.ajqmgabb.client.controllers.GameController;
import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.render.GameRenderer;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.entity.PowerUp;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.BombPlaceMessage;
import fr.sae2026.s4.ajqmgabb.common.network.PlayerMoveMessage;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Boucle de jeu en ligne.
 *
 * Responsabilités :
 *  - Envoi des inputs du joueur local au serveur (mouvement, bombe)
 *  - Rendu de l'état reçu du serveur (via {@link GameController} observateur)
 *
 * La logique de jeu (collision, détonation, mort) reste 100% côté serveur.
 */
public class OnlineGameLoop extends GameLoop {

    private final int                 localPlayerId;
    private final Maze                maze;
    private final List<PlayerView>    playerViews;
    private final List<BombView>      bombs      = new ArrayList<>();
    private final List<ExplosionView> explosions = new ArrayList<>();
    private final List<PowerUp>       powerUps   = new ArrayList<>();
    private final GameRenderer        renderer;
    private final Canvas              canvas;
    private final InputHandler        input      = new InputHandler();

    private PlayerView     localPlayer;
    private GameController gameController;

    OnlineGameLoop(int localPlayerId, Maze maze, List<PlayerView> playerViews, int tileSize) {
        this.localPlayerId = localPlayerId;
        this.maze          = maze;
        this.playerViews   = playerViews;
        this.renderer      = new GameRenderer(maze, tileSize);
        this.renderer.setLocalPlayerId(localPlayerId);
        this.canvas        = new Canvas(renderer.canvasWidth(), renderer.canvasHeight());
        this.localPlayer   = playerViews.stream()
                .filter(p -> p.getId() == localPlayerId)
                .findFirst().orElse(null);
    }

    // -----------------------------------------------------------------------
    // Template Method — étapes
    // -----------------------------------------------------------------------

    @Override
    protected void buildScene() {
        App.setSceneRoot(new VBox(canvas));
        App.resizeStage(renderer.canvasWidth(), renderer.canvasHeight());
        App.getMainStage().setTitle("Bomberman — En ligne");
        AudioManager.getInstance().play();
    }

    @Override
    protected void setupInput() {
        input.attach(App.getScene());
        gameController = new GameController(localPlayerId, playerViews, bombs, explosions, maze, powerUps);
        NetworkManager.getInstance().addObserver(gameController);
        NetworkManager.getInstance().addUdpObserver(gameController);
        NetworkManager.getInstance().startUdp(localPlayerId);
    }

    @Override
    protected void onTick(long now, long nowMs) {
        if (localPlayer != null && localPlayer.isAlive()) {
            input.setSpeedMode(localPlayer.isSpeedBoosted());
            Direction dir = input.pollMove(now);
            if (dir != null) NetworkManager.getInstance().send(new PlayerMoveMessage(dir));
            if (input.pollBomb(now)) {
                NetworkManager.getInstance().send(new BombPlaceMessage());
                AudioManager.getInstance().playExplosion();
            }
        }
        // Avancer la position visuelle de tous les joueurs vers leur cible serveur
        for (PlayerView pv : playerViews) pv.update(nowMs);
        List<Player> allForRender = new ArrayList<>(playerViews);
        renderer.render(canvas.getGraphicsContext2D(), maze, allForRender,
                        bombs, explosions, powerUps, gameController.getNuclearBomb(), nowMs);
    }

    @Override
    protected void cleanup() {
        input.detach(App.getScene());
        if (gameController != null) {
            NetworkManager.getInstance().removeObserver(gameController);
            NetworkManager.getInstance().removeUdpObserver(gameController);
            gameController = null;
        }
        NetworkManager.getInstance().stopUdp();
    }
}
