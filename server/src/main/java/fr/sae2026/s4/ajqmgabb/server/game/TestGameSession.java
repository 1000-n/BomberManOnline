package fr.sae2026.s4.ajqmgabb.server.game;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.factory.DFSMazeFactory;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.BombExplodeMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameOverMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameStateMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;

import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Test manuel de la boucle de jeu (GameSession).
 * Lancer avec :
 *   mvn exec:java -pl server -Dexec.mainClass="fr.sae2026.s4.ajqmgabb.server.game.TestGameSession"
 *
 * Scénario :
 *   - Deux joueurs à la même position de spawn (J2 a 1 PV pour mourir au 1er coup).
 *   - J1 pose une bombe après 500 ms puis s'écarte.
 *   - La bombe explose après 3 s, J2 meurt → fin de partie détectée.
 *   - On mesure aussi combien de ticks se sont produits pour vérifier les ~60 FPS.
 */
public class TestGameSession {

    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== Test de la boucle de jeu ===\n");

        // ------------------------------------------------------------------ //
        // 1. Génération du labyrinthe                                         //
        // ------------------------------------------------------------------ //
        Maze maze = new DFSMazeFactory(42L).create(13, 13, 2); // seed fixe
        System.out.println("Carte 13x13 générée :");
        System.out.println(maze);

        List<Cell> spawns = maze.getSpawnPoints();
        if (spawns.size() < 2) {
            System.out.println("ECHEC — pas assez de spawns générés : " + spawns.size());
            return;
        }
        int sx = spawns.get(0).getX();
        int sy = spawns.get(0).getY();
        System.out.printf("Spawn choisi : (%d, %d)%n%n", sx, sy);

        // ------------------------------------------------------------------ //
        // 2. Joueurs                                                           //
        //    J1 : stats normales                                               //
        //    J2 : 1 PV, même position → mourra au premier coup de bombe       //
        // ------------------------------------------------------------------ //
        Player p1 = new Player(1, sx, sy);
        Player p2 = new Player(2, sx, sy,
                1, Player.DEFAULT_MAX_BOMBS, Player.DEFAULT_BOMB_RANGE,
                Player.DEFAULT_RECHARGE_MS);

        // ------------------------------------------------------------------ //
        // 3. Lobby fictif : broadcast imprime au lieu d'envoyer sur le réseau //
        // ------------------------------------------------------------------ //
        AtomicInteger tickCount   = new AtomicInteger(0);
        AtomicBoolean gameEnded   = new AtomicBoolean(false);
        long          startTimeMs = System.currentTimeMillis();

        Lobby lobby = new Lobby("test-id", "Partie test") {
            @Override
            public void broadcast(Message msg) {
                switch (msg.getType()) {

                    case GAME_STATE -> {
                        int n = tickCount.incrementAndGet();
                        // Afficher 1 état sur 60 pour ne pas noyer la console
                        if (n % 60 == 0) {
                            GameStateMessage gs = (GameStateMessage) msg;
                            long elapsed = System.currentTimeMillis() - startTimeMs;
                            System.out.printf("[t=%.1fs | tick %d] ", elapsed / 1000.0, n);
                            for (GameStateMessage.PlayerState ps : gs.getPlayers()) {
                                System.out.printf("J%d(%d,%d) HP=%d%s  ",
                                        ps.id(), ps.x(), ps.y(), ps.hp(),
                                        ps.alive() ? "" : " MORT");
                            }
                            System.out.printf("| bombes actives : %d%n", gs.getBombs().length);
                        }
                    }

                    case BOMB_EXPLODE -> {
                        BombExplodeMessage bm = (BombExplodeMessage) msg;
                        int[] cells = bm.getAffectedCells();
                        System.out.printf("%n[BOMBE %d EXPLOSE] %d cellules touchées : ",
                                bm.getBombId(), cells.length / 2);
                        for (int i = 0; i < cells.length; i += 2)
                            System.out.printf("(%d,%d) ", cells[i], cells[i + 1]);
                        System.out.println();
                    }

                    case PLAYER_DEATH ->
                        System.out.printf("[MORT] Joueur éliminé%n");

                    case GAME_OVER -> {
                        GameOverMessage gom = (GameOverMessage) msg;
                        long elapsed = System.currentTimeMillis() - startTimeMs;
                        System.out.printf("%n[FIN DE PARTIE à t=%.1fs] Vainqueur : %s (id=%d)%n",
                                elapsed / 1000.0, gom.getWinnerPseudo(), gom.getWinnerId());
                        gameEnded.set(true);
                    }

                    default -> {}
                }
            }
        };

        // ------------------------------------------------------------------ //
        // 4. Créer et démarrer la session                                     //
        // ------------------------------------------------------------------ //
        GameSession session = new GameSession(lobby, maze, List.of(p1, p2), new HashMap<>());
        session.start();
        System.out.println("Session démarrée. J1 et J2 en (" + sx + "," + sy + ")\n");

        // ------------------------------------------------------------------ //
        // 5. Actions simulées                                                  //
        // ------------------------------------------------------------------ //

        // Après 500 ms : J1 pose une bombe et part vers la droite
        Thread.sleep(500);
        System.out.println("[Action] J1 pose une bombe en (" + p1.getX() + "," + p1.getY() + ")");
        session.enqueueBombPlace(1);

        Thread.sleep(50);
        session.enqueueMove(1, Direction.RIGHT);
        session.enqueueMove(1, Direction.RIGHT);
        System.out.println("[Action] J1 se déplace à droite (x2)");

        // ------------------------------------------------------------------ //
        // 6. Attendre la fin de la partie (max 15 s)                          //
        // ------------------------------------------------------------------ //
        session.join(15_000);

        // ------------------------------------------------------------------ //
        // 7. Bilan                                                             //
        // ------------------------------------------------------------------ //
        long totalMs = System.currentTimeMillis() - startTimeMs;
        System.out.println("\n--- Bilan ---");
        System.out.printf("Durée totale    : %d ms%n", totalMs);
        System.out.printf("Ticks produits  : %d%n", tickCount.get());
        System.out.printf("FPS moyen       : %.1f (attendu ~60)%n",
                tickCount.get() * 1000.0 / totalMs);
        System.out.println("Partie terminée : " + (gameEnded.get() ? "OUI" : "NON (timeout)"));
    }
}
