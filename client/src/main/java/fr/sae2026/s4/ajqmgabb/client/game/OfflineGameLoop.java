package fr.sae2026.s4.ajqmgabb.client.game;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.audio.AudioManager;
import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.render.GameRenderer;
import fr.sae2026.s4.ajqmgabb.client.ui.AudioBar;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.GameState;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import javafx.animation.PauseTransition;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Boucle de jeu hors ligne (contre IA).
 *
 * Responsabilités :
 *  - Traitement des inputs joueur humain
 *  - Tick IA (même cooldown que le joueur humain)
 *  - Physique bombes / explosions / réactions en chaîne
 *  - Détection fin de partie (victoire / défaite)
 *  - Rendu via GameRenderer
 */
public class OfflineGameLoop extends GameLoop {

    private static final long AI_TICK_COOLDOWN_NS = 150_000_000L; // 150 ms

    private final Maze                maze;
    private final PlayerView          humanPlayer;
    private final List<Player>        allPlayers;
    private final List<AIPlayer>      aiPlayers;
    private final List<BombView>      bombs      = new ArrayList<>();
    private final List<ExplosionView> explosions = new ArrayList<>();
    private final GameRenderer        renderer;
    private final Canvas              canvas;
    private final InputHandler        input      = new InputHandler();

    private long lastAiTickNs = 0;

    OfflineGameLoop(Maze maze, PlayerView humanPlayer,
                    List<Player> allPlayers, List<AIPlayer> aiPlayers, int tileSize) {
        this.maze        = maze;
        this.humanPlayer = humanPlayer;
        this.allPlayers  = allPlayers;
        this.aiPlayers   = aiPlayers;
        this.renderer    = new GameRenderer(maze, tileSize);
        this.canvas      = new Canvas(renderer.canvasWidth(), renderer.canvasHeight());
    }

    // -----------------------------------------------------------------------
    // Template Method — étapes
    // -----------------------------------------------------------------------

    @Override
    protected void buildScene() {
        App.setSceneRoot(new VBox(canvas, AudioBar.build()));
        App.resizeStage(renderer.canvasWidth(), renderer.canvasHeight() + 44);
        App.getMainStage().setTitle("Bomberman — Flèches : déplacer | Espace : bombe");
        AudioManager.getInstance().play();
    }

    @Override
    protected void setupInput() {
        input.attach(App.getScene());
    }

    @Override
    protected void onTick(long now, long nowMs) {
        if (!gameOver) {
            processHumanInput(now, nowMs);
            processAiTick(now, nowMs);
        }
        updatePlayers(nowMs);
        updateBombs(nowMs);
        explosions.removeIf(exp -> !exp.isActive(nowMs));

        // Toujours rendre — y compris sur la frame du game over pour afficher les cadavres
        renderer.render(canvas.getGraphicsContext2D(), maze, allPlayers, bombs, explosions, nowMs);

        if (!gameOver) checkGameOver();
    }

    @Override
    protected void cleanup() {
        input.detach(App.getScene());
    }

    // -----------------------------------------------------------------------
    // Logique de tick
    // -----------------------------------------------------------------------

    private void processHumanInput(long now, long nowMs) {
        if (!humanPlayer.isAlive()) return;
        Direction dir = input.pollMove(now);
        if (dir != null) humanPlayer.move(dir, maze, new ArrayList<>(bombs), allPlayers);
        if (input.pollBomb(now)) {
            BombView b = humanPlayer.placeBomb(nowMs);
            if (b != null) {
                bombs.add(b);
                AudioManager.getInstance().playExplosion();
            }
        }
    }

    private void processAiTick(long now, long nowMs) {
        if (aiPlayers.isEmpty() || now - lastAiTickNs <= AI_TICK_COOLDOWN_NS) return;
        lastAiTickNs = now;
        List<Bomb> bombsForAI = new ArrayList<>(bombs);
        GameState state = new GameState(maze, allPlayers, bombsForAI);
        for (AIPlayer ai : aiPlayers) {
            if (!ai.getPlayer().isAlive()) continue;
            switch (ai.act(state)) {
                case MOVE_UP    -> ai.getPlayer().move(Direction.UP,    maze, bombsForAI, allPlayers);
                case MOVE_DOWN  -> ai.getPlayer().move(Direction.DOWN,  maze, bombsForAI, allPlayers);
                case MOVE_LEFT  -> ai.getPlayer().move(Direction.LEFT,  maze, bombsForAI, allPlayers);
                case MOVE_RIGHT -> ai.getPlayer().move(Direction.RIGHT, maze, bombsForAI, allPlayers);
                case PLACE_BOMB -> {
                    Bomb b = ai.getPlayer().placeBomb(nowMs);
                    if (b instanceof BombView bv) {
                        bombs.add(bv);
                        AudioManager.getInstance().playExplosion();
                    }
                }
                default -> {}
            }
        }
    }

    private void updatePlayers(long nowMs) {
        for (Player p : allPlayers) p.update(nowMs);
    }

    private void updateBombs(long nowMs) {
        List<ExplosionView> nouvelles = new ArrayList<>();
        for (BombView b : bombs) {
            ExplosionView exp = b.update(nowMs, maze, allPlayers);
            if (exp != null) nouvelles.add(exp);
        }
        // Réactions en chaîne
        boolean chain = true;
        while (chain) {
            chain = false;
            for (BombView b : bombs) {
                if (b.hasExploded()) continue;
                for (ExplosionView exp : nouvelles) {
                    if (exp.containsCell(b.getX(), b.getY())) {
                        ExplosionView triggered = b.triggerChain(nowMs, maze, allPlayers);
                        if (triggered != null) { nouvelles.add(triggered); chain = true; }
                        break;
                    }
                }
            }
        }
        explosions.addAll(nouvelles);
        bombs.removeIf(BombView::hasExploded);
    }

    private void checkGameOver() {
        boolean humanDead = !humanPlayer.isAlive();
        long alive = allPlayers.stream().filter(Player::isAlive).count();
        if (!humanDead && alive > 1) return;

        gameOver = true;
        Player winner = allPlayers.stream().filter(Player::isAlive).findFirst().orElse(null);
        boolean isWinner = winner != null && winner.getId() == humanPlayer.getId();

        if (isWinner) {
            renderer.setWon(true);
            AudioManager.getInstance().playWin();
            PauseTransition delay = new PauseTransition(Duration.seconds(15));
            delay.setOnFinished(e -> App.showGameOver("", true, false));
            delay.play();
        } else {
            stop();
            String pseudo = winner == null ? "" : "IA #" + winner.getId();
            App.showGameOver(pseudo, false, false);
        }
    }
}
