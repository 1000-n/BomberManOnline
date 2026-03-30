package fr.sae2026.s4.ajqmgabb.server.game;

import fr.sae2026.s4.ajqmgabb.common.dto.GameStateDTO;
import fr.sae2026.s4.ajqmgabb.common.dto.PlayerDTO;
import fr.sae2026.s4.ajqmgabb.common.logger.Logger;
import fr.sae2026.s4.ajqmgabb.common.model.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.messages.GameStateMessage;
import fr.sae2026.s4.ajqmgabb.server.ClientHandler;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;

import java.util.List;

/**
 * Thread de boucle de jeu — s'exécute à 60 itérations/seconde.
 *
 * <p>Responsabilités :</p>
 * <ul>
 *   <li>Appliquer les mouvements des joueurs (validés contre le labyrinthe).</li>
 *   <li>Gérer les bombes (pose, explosion, dégâts).</li>
 *   <li>Détecter les morts et la fin de partie.</li>
 *   <li>Diffuser l'état du jeu aux clients à chaque N itérations.</li>
 * </ul>
 *
 * <p>Accès concurrent : les {@link ClientHandler} écrivent leurs intentions
 * ({@code pendingMove}, {@code pendingBombPlace}) que cette boucle lit et réinitialise.
 * Utiliser {@code synchronized} ou des champs {@code volatile} pour la visibilité.</p>
 */
public class GameSession extends Thread {

    private static final int TARGET_FPS = 60;
    private static final long FRAME_MS = 1000L / TARGET_FPS;
    private static final int BROADCAST_EVERY_N_FRAMES = 2;

    private final Lobby lobby;
    private final Maze maze;
    private volatile boolean running;
    private long frameNumber = 0;

    public GameSession(Lobby lobby, Maze maze) {
        this.lobby = lobby;
        this.maze = maze;
        setDaemon(true);
        setName("GameSession-" + lobby.getId());
    }

    @Override
    public void run() {
        Logger.getInstance().info("Partie démarrée : " + lobby.getName());
        running = true;

        while (running) {
            long start = System.currentTimeMillis();

            update();

            if (frameNumber % BROADCAST_EVERY_N_FRAMES == 0) {
                broadcastState();
            }

            frameNumber++;

            long elapsed = System.currentTimeMillis() - start;
            long sleep = FRAME_MS - elapsed;
            if (sleep > 0) {
                try { Thread.sleep(sleep); } catch (InterruptedException e) { running = false; }
            }
        }

        Logger.getInstance().info("Partie terminée : " + lobby.getName());
    }

    private synchronized void update() {
        List<ClientHandler> players = lobby.getPlayers();
        synchronized (players) {
            for (ClientHandler handler : players) {
                // TODO: appliquer handler.getPendingMove() au modèle de joueur
                // TODO: appliquer handler.isPendingBombPlace()
                handler.clearPendingActions();
            }
        }
        // TODO: mettre à jour les bombes (timer → explosion)
        // TODO: vérifier les morts
        // TODO: vérifier la fin de partie
    }

    private void broadcastState() {
        // TODO: construire le GameStateDTO à partir des joueurs en vie
        List<PlayerDTO> playerDTOs = List.of(); // à remplacer
        GameStateDTO dto = new GameStateDTO(frameNumber, playerDTOs);
        lobby.broadcast(new GameStateMessage(dto));
    }

    public void stopSession() { running = false; }
}
