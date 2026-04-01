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
 * Contrôleur de jeu pour le mode multijoueur en réseau (non-FXML).
 *
 * Implémente {@link NetworkObserver} pour recevoir les messages du serveur.
 * Maintient les listes d'entités partagées avec l'AnimationTimer de rendu :
 *  - players    : positions et PV synchronisés depuis GameStateMessage
 *  - bombs      : liste reconstruite à chaque GameStateMessage
 *  - explosions : créées depuis BombExplodeMessage, expirées au fil du temps
 *
 * La logique de jeu (collision, détonation) reste 100% côté serveur.
 * Ce contrôleur ne fait que refléter l'état serveur pour le rendu.
 */
public class GameController implements NetworkObserver, UdpPositionObserver {

    private final int localPlayerId;

    /** Listes partagées avec l'AnimationTimer — accédées sur le thread JavaFX. */
    private final List<PlayerView>    players;
    private final List<BombView>      bombs;
    private final List<ExplosionView> explosions;
    private final Maze                maze;

    /** Lookup rapide par ID joueur. */
    private final Map<Integer, PlayerView> playerById;

    /** Joueur fictif propriétaire des BombView côté client (pas de logique serveur). */
    private final Player dummyOwner = new Player(0, 0, 0);

    private final List<PowerUp> powerUps;

    private NuclearBomb nuclearBomb     = null;
    private boolean     alarmPlaying    = false;
    private Runnable    onWin           = null;

    public void setOnWin(Runnable onWin) { this.onWin = onWin; }

    public NuclearBomb getNuclearBomb() { return nuclearBomb; }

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

    // -----------------------------------------------------------------------
    // NetworkObserver — appelé sur le thread JavaFX (via Platform.runLater)
    // -----------------------------------------------------------------------

    @Override
    public void onMessage(Message message) {
        switch (message.getType()) {

            case GAME_STATE     -> handleGameState((GameStateMessage) message);
            case BOMB_EXPLODE   -> handleBombExplode((BombExplodeMessage) message);
            case NUCLEAR_EXPLODE -> handleNuclearExplode((NuclearExplodeMessage) message);
            case GAME_OVER      -> handleGameOver((GameOverMessage) message);
            default -> {}
        }
    }

    // -----------------------------------------------------------------------
    // Handlers
    // -----------------------------------------------------------------------

    private void handleGameState(GameStateMessage gs) {
        long nowMs = System.nanoTime() / 1_000_000;

        // Synchroniser la position, les PV et les effets de chaque joueur
        for (GameStateMessage.PlayerState ps : gs.getPlayers()) {
            PlayerView pv = playerById.get(ps.id());
            if (pv != null) {
                pv.syncFromServer(ps.x(), ps.y(), ps.hp());
                pv.setAvailableBombs(ps.availableBombs());
                // Refresh des effets actifs : expirent ~200 ms après le dernier tick les confirmant
                if (ps.speedBoosted()) pv.activateSpeedBoost(nowMs + 200);
                if (ps.invincible())   pv.activateStar(nowMs + 200);
            }
        }

        // Reconstruire la liste des bombes depuis le snapshot (le serveur fait autorité)
        bombs.clear();
        for (GameStateMessage.BombState bs : gs.getBombs()) {
            long placedAt = nowMs - (Bomb.DEFAULT_FUSE_MS - Math.min(Bomb.DEFAULT_FUSE_MS, bs.fuseRemainingMs()));
            BombView bv = new BombView(bs.x(), bs.y(), dummyOwner, 2, placedAt, bs.id() % 8);
            bombs.add(bv);
        }

        // Reconstruire les power-ups depuis le snapshot (le serveur fait autorité)
        powerUps.clear();
        for (GameStateMessage.PowerUpState ps : gs.getPowerUps()) {
            powerUps.add(new PowerUp(ps.x(), ps.y(), ps.type()));
        }

        // Synchroniser la bombe nucléaire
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

        // Les explosions expirées sont purgées dans OnlineGameLoop.onTick() avec le même nowMs que le renderer.
    }

    private void handleBombExplode(BombExplodeMessage bem) {
        int[] flat = bem.getAffectedCells();
        List<int[]> cells = new ArrayList<>(flat.length / 2);
        for (int i = 0; i + 1 < flat.length; i += 2) {
            int cx = flat[i], cy = flat[i + 1];
            cells.add(new int[]{cx, cy});
            // Mettre à jour le maze client : les murs cassables deviennent du sol
            if (maze.inBounds(cx, cy) && maze.getCell(cx, cy).getType() == CellType.DESTRUCTIBLE_WALL) {
                maze.getCell(cx, cy).setType(CellType.FLOOR);
            }
        }
        long nowMs = System.nanoTime() / 1_000_000;
        Explosion base = new Explosion(cells, nowMs, Explosion.DEFAULT_DURATION_MS);
        explosions.add(new ExplosionView(base, bem.getBombId() % 8));
    }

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

    // -----------------------------------------------------------------------
    // UdpPositionObserver — positions reçues via UDP (fraîcheur > fiabilité)
    // -----------------------------------------------------------------------

    @Override
    public void onUdpPositions(long frameNumber, UdpPositionPacket.PlayerPos[] positions) {
        for (UdpPositionPacket.PlayerPos pos : positions) {
            PlayerView pv = playerById.get(pos.id());
            if (pv != null) pv.setPosition(pos.x(), pos.y());
            // setPosition est overridé dans PlayerView avec la logique de threshold
        }
    }
}
