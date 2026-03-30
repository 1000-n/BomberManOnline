package fr.sae2026.s4.ajqmgabb.client.controller;

import fr.sae2026.s4.ajqmgabb.client.model.BombView;
import fr.sae2026.s4.ajqmgabb.client.model.PlayerView;
import fr.sae2026.s4.ajqmgabb.client.network.MessageListener;
import fr.sae2026.s4.ajqmgabb.client.network.NetworkManager;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.messages.BombExplodeMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.GameInitMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.GameOverMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.GameStateMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.BombPlaceMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.PlayerMoveMessage;
import fr.sae2026.s4.ajqmgabb.common.network.messages.PlayerMoveMessage.Direction;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Contrôleur principal du jeu (MVC — Controller).
 * Gère les entrées clavier, le rendu sur Canvas, et les mises à jour réseau.
 *
 * <p>S'abonne au {@link NetworkManager} (pattern Observateur) pour recevoir
 * les événements serveur (positions, explosions, fin de partie).</p>
 *
 * <p>Vue associée : {@code game.fxml}</p>
 */
public class GameController implements MessageListener {

    @FXML private Canvas gameCanvas;
    @FXML private Label hpLabel;
    @FXML private Label bombLabel;
    @FXML private TextArea chatArea;
    @FXML private TextField chatInput;

    private GraphicsContext gc;
    private AnimationTimer animationTimer;

    // Modèles visuels (côté client uniquement)
    private final List<PlayerView> playerViews = new ArrayList<>();
    private final List<BombView> bombViews = new ArrayList<>();

    private int localPlayerId;
    private int cellSizePx = 48;

    @FXML
    public void initialize() {
        gc = gameCanvas.getGraphicsContext2D();
        NetworkManager.getInstance().addListener(this);

        // Écoute des touches clavier sur le canvas
        gameCanvas.setFocusTraversable(true);
        gameCanvas.setOnKeyPressed(this::handleKeyPressed);

        startAnimationLoop();
    }

    /** Boucle de rendu JavaFX (indépendante de la boucle serveur). */
    private void startAnimationLoop() {
        animationTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                update();
                render();
            }
        };
        animationTimer.start();
    }

    /** Met à jour les animations de tous les éléments visuels. */
    private void update() {
        for (PlayerView pv : playerViews) pv.update();
        for (BombView bv : bombViews) bv.update();
    }

    /** Dessine l'état courant sur le Canvas. */
    private void render() {
        gc.clearRect(0, 0, gameCanvas.getWidth(), gameCanvas.getHeight());
        // TODO: dessiner le labyrinthe (cases)
        // TODO: dessiner les bombes
        // TODO: dessiner les joueurs (pv.getCurrentSprite() à pv.getRenderX(), pv.getRenderY())
        // TODO: dessiner les explosions
    }

    private void handleKeyPressed(KeyEvent event) {
        Direction dir = switch (event.getCode()) {
            case UP, Z    -> Direction.UP;
            case DOWN, S  -> Direction.DOWN;
            case LEFT, Q  -> Direction.LEFT;
            case RIGHT, D -> Direction.RIGHT;
            default -> null;
        };
        if (dir != null) {
            NetworkManager.getInstance().send(new PlayerMoveMessage(localPlayerId, dir));
            return;
        }
        if (event.getCode() == KeyCode.SPACE) {
            NetworkManager.getInstance().send(new BombPlaceMessage(localPlayerId));
        }
    }

    @FXML
    private void onSendChat() {
        String text = chatInput.getText().trim();
        if (text.isEmpty()) return;
        chatInput.clear();
        NetworkManager.getInstance().send(
                new fr.sae2026.s4.ajqmgabb.common.network.messages.ChatMessage(
                        localPlayerId, "moi", text, System.currentTimeMillis()));
    }

    @Override
    public void onMessage(Message message) {
        if (message == null) return;
        switch (message.getType()) {
            case GAME_INIT -> {
                GameInitMessage msg = (GameInitMessage) message;
                localPlayerId = msg.data().localPlayerId();
                cellSizePx = msg.data().cellSizePx();
                // TODO: initialiser les PlayerView et BombView à partir de msg.data()
                NetworkManager.getInstance().send(
                        new fr.sae2026.s4.ajqmgabb.common.network.messages.GameInitAckMessage(localPlayerId));
            }
            case GAME_STATE -> {
                GameStateMessage msg = (GameStateMessage) message;
                // TODO: mettre à jour les positions des PlayerView depuis msg.state().players()
            }
            case BOMB_PLACE -> {
                // TODO: créer un BombView et l'ajouter à bombViews
            }
            case BOMB_EXPLODE -> {
                BombExplodeMessage msg = (BombExplodeMessage) message;
                // TODO: retirer la bombe, créer l'animation d'explosion
            }
            case GAME_OVER -> {
                GameOverMessage msg = (GameOverMessage) message;
                Platform.runLater(() -> chatArea.appendText("Fin de partie ! Vainqueur : " + msg.winnerPseudo() + "\n"));
                animationTimer.stop();
            }
            case CHAT -> {
                fr.sae2026.s4.ajqmgabb.common.network.messages.ChatMessage msg =
                        (fr.sae2026.s4.ajqmgabb.common.network.messages.ChatMessage) message;
                Platform.runLater(() -> chatArea.appendText("[" + msg.pseudo() + "] " + msg.content() + "\n"));
            }
            default -> {}
        }
    }

    public void cleanup() {
        animationTimer.stop();
        NetworkManager.getInstance().removeListener(this);
    }
}
