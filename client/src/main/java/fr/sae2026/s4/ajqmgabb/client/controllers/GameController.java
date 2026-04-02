package fr.sae2026.s4.ajqmgabb.client.controllers;

import fr.sae2026.s4.ajqmgabb.client.App;
import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.ExplosionView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkObserver;
import fr.sae2026.s4.ajqmgabb.client.network.UdpPositionObserver;
import fr.sae2026.s4.ajqmgabb.common.network.udp.UdpPositionPacket;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Bomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Explosion;
import fr.sae2026.s4.ajqmgabb.common.model.entity.NuclearBomb;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.entity.PowerUp;
import fr.sae2026.s4.ajqmgabb.common.model.maze.CellType;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.*;

import fr.sae2026.s4.ajqmgabb.client.audio.AudioManager;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The core gameplay controller for the online multiplayer mode.
 * This class operates under a "Thin Client / Authoritative Server" architecture.
 * It contains ZERO game logic (no collision detection, no detonation timers). Instead,
 * it acts purely as a synchronized mirror of the server's state.
 * * It implements {@link NetworkObserver} (for reliable TCP state/events) and
 * {@link UdpPositionObserver} (for fast, unreliable movement updates).
 * The shared lists (players, bombs, explosions) are updated here and concurrently
 * read by the JavaFX AnimationTimer (the renderer) to draw the frame.
 */
public class GameController implements NetworkObserver, UdpPositionObserver {

    private final int localPlayerId;

    /** Shared memory with the rendering engine (AnimationTimer) — must be updated safely. */
    private final List<PlayerView>    players;
    private final List<BombView>      bombs;
    private final List<ExplosionView> explosions;
    private final Maze                maze;
    private final List<PowerUp>       powerUps;

    /** Fast lookup table to quickly map an incoming server ID to a local PlayerView. */
    private final Map<Integer, PlayerView> playerById;

    /** * A lightweight, dummy player entity used solely to satisfy the client-side
     * Bomb constructor. The client doesn't need to know who owns the bomb for logic,
     * just for rendering.
     */
    private final Player dummyOwner = new Player(0, 0, 0);

    private NuclearBomb nuclearBomb     = null;
    private boolean     alarmPlaying    = false;
    private Runnable    onWin           = null;

    /**
     * Registers a callback to be executed specifically when the local player wins.
     * @param onWin The runnable sequence to execute upon victory.
     */
    public void setOnWin(Runnable onWin) { this.onWin = onWin; }

    /**
     * @return The currently active nuclear bomb, or null if none is on the map.
     */
    public NuclearBomb getNuclearBomb() { return nuclearBomb; }

    /**
     * Constructs the GameController, injecting the shared rendering lists.
     * * @param localPlayerId The network ID of the client's player.
     * @param players       The shared list of player views.
     * @param bombs         The shared list of active bomb views.
     * @param explosions    The shared list of active explosion views.
     * @param maze          The static maze structure (updated only on block destruction).
     * @param powerUps      The shared list of available power-ups on the map.
     */
    public GameController(int localPlayerId,
                          List<PlayerView>    players,
                          List<BombView>      bombs,
                          List<ExplosionView> explosions,
                          Maze                maze,
                          List<PowerUp>       powerUps) {
        this.localPlayerId = localPlayerId;
        this.players       = players;
        this.bombs         = bombs;
        this.explosions    = explosions;
        this.maze          = maze;
        this.powerUps      = powerUps;
        this.playerById    = players.stream()
                .collect(Collectors.toMap(Player::getId, Function.identity()));
    }

    /**
     * Intercepts incoming reliable TCP messages from the server and dispatches them
     * to the appropriate handler methods.
     * * @param message The parsed network message.
     */
    @Override
    public void onMessage(Message message) {
        switch (message.getType()) {
            case GAME_STATE      -> handleGameState((GameStateMessage) message);
            case BOMB_EXPLODE    -> handleBombExplode((BombExplodeMessage) message);
            case NUCLEAR_EXPLODE -> handleNuclearExplode((NuclearExplodeMessage) message);
            case GAME_OVER       -> handleGameOver((GameOverMessage) message);
            default -> {}
        }
    }

    /**
     * Processes a full state snapshot from the server.
     * Because the server is authoritative, we completely trust its state.
     * We sync player HP/Buffs, and completely clear and rebuild the bombs and
     * power-ups lists based on what the server sees.
     *
     * @param gs The GameStateMessage containing the snapshot of all entities.
     */
    private void handleGameState(GameStateMessage gs) {
        long nowMs = System.nanoTime() / 1_000_000;

        for (GameStateMessage.PlayerState ps : gs.getPlayers()) {
            PlayerView pv = playerById.get(ps.id());
            if (pv != null) {
                pv.syncFromServer(ps.x(), ps.y(), ps.hp());
                pv.setAvailableBombs(ps.availableBombs());
                if (ps.speedBoosted()) pv.activateSpeedBoost(nowMs + 200);
                if (ps.invincible())   pv.activateStar(nowMs + 200);
            }
        }

        bombs.clear();
        for (GameStateMessage.BombState bs : gs.getBombs()) {
            long placedAt = nowMs - (Bomb.DEFAULT_FUSE_MS - Math.min(Bomb.DEFAULT_FUSE_MS, bs.fuseRemainingMs()));
            BombView bv = new BombView(bs.x(), bs.y(), dummyOwner, 2, placedAt, bs.id() % 8);
            bombs.add(bv);
        }

        powerUps.clear();
        for (GameStateMessage.PowerUpState ps : gs.getPowerUps()) {
            powerUps.add(new PowerUp(ps.x(), ps.y(), ps.type()));
        }

        GameStateMessage.NuclearBombState ns = gs.getNuclearBomb();
        if (ns != null) {
            nuclearBomb = NuclearBomb.fromServerState(ns.x(), ns.y(), ns.activated(), ns.countdownRemainingMs());
            if (ns.activated() && !alarmPlaying) {
                AudioManager.getInstance().playNuclearAlarm();
                alarmPlaying = true;
            }
        } else {
            nuclearBomb = null;
        }
    }

    /**
     * Handles a standard bomb explosion event.
     * It parses the affected coordinates, visually updates the local maze by turning
     * destroyed walls into floor cells, and spawns the visual explosion sprites.
     *
     * @param bem The message containing the precise cells hit by the blast.
     */
    private void handleBombExplode(BombExplodeMessage bem) {
        int[] flat = bem.getAffectedCells();
        List<int[]> cells = new ArrayList<>(flat.length / 2);

        for (int i = 0; i + 1 < flat.length; i += 2) {
            int cx = flat[i], cy = flat[i + 1];
            cells.add(new int[]{cx, cy});

            if (maze.inBounds(cx, cy) && maze.getCell(cx, cy).getType() == CellType.DESTRUCTIBLE_WALL) {
                maze.getCell(cx, cy).setType(CellType.FLOOR);
            }
        }

        long nowMs = System.nanoTime() / 1_000_000;
        Explosion base = new Explosion(cells, nowMs, Explosion.DEFAULT_DURATION_MS);
        explosions.add(new ExplosionView(base, bem.getBombId() % 8));
    }

    /**
     * Handles the catastrophic nuclear explosion event.
     * Similar to a standard bomb, but processes a massive area of effect, creates
     * a longer-lasting visual explosion, and manages the specialized audio cues.
     *
     * @param nem The message containing the nuclear blast radius.
     */
    private void handleNuclearExplode(NuclearExplodeMessage nem) {
        int[] flat = nem.getAffectedCells();
        List<int[]> cells = new ArrayList<>(flat.length / 2);

        for (int i = 0; i + 1 < flat.length; i += 2) {
            int cx = flat[i], cy = flat[i + 1];
            cells.add(new int[]{cx, cy});
            if (maze.inBounds(cx, cy) && maze.getCell(cx, cy).getType() == CellType.DESTRUCTIBLE_WALL) {
                maze.getCell(cx, cy).setType(CellType.FLOOR);
            }
        }

        long nowMs = System.nanoTime() / 1_000_000;
        explosions.add(new ExplosionView(new Explosion(cells, nowMs, 2_500L), 3));

        nuclearBomb  = null;
        alarmPlaying = false;
        AudioManager.getInstance().stopNuclearAlarmAndPlayBigBoom();
    }

    /**
     * Terminates the game session upon receiving the final result from the server.
     * If the local player is the winner and an {@code onWin} sequence is defined,
     * it plays the victory animation and pauses for 15 seconds before transitioning
     * to the Game Over screen. Otherwise, it transitions immediately.
     *
     * @param gom The message containing the ID and name of the winning player.
     */
    private void handleGameOver(GameOverMessage gom) {
        NetworkManager.getInstance().removeObserver(this);
        boolean isWinner = gom.getWinnerId() == localPlayerId;

        if (isWinner && onWin != null) {
            onWin.run();
            PauseTransition delay = new PauseTransition(Duration.seconds(15));
            delay.setOnFinished(e -> App.showGameOver(gom.getWinnerPseudo(), true, true));
            delay.play();
        } else {
            App.showGameOver(gom.getWinnerPseudo(), isWinner, true);
        }
    }

    /**
     * Receives fast-paced coordinate updates via UDP.
     * UDP prioritizes freshness over reliability. If a packet is lost, it doesn't matter
     * because the next one will overwrite it. This ensures smooth movement interpolation
     * without TCP overhead dragging down the framerate.
     *
     * @param frameNumber The server frame sequence number (used to drop out-of-order packets).
     * @param positions   The array of updated player coordinates.
     */
    @Override
    public void onUdpPositions(long frameNumber, UdpPositionPacket.PlayerPos[] positions) {
        for (UdpPositionPacket.PlayerPos pos : positions) {
            PlayerView pv = playerById.get(pos.id());
            if (pv != null) {
                pv.setPosition(pos.x(), pos.y());
            }
        }
    }
}