package fr.sae2026.s4.ajqmgabb.server.game;

import fr.sae2026.s4.ajqmgabb.common.model.ai.AIPlayer;
import fr.sae2026.s4.ajqmgabb.common.model.ai.AggressiveStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.MixedStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.ai.SurvivalStrategy;
import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;
import fr.sae2026.s4.ajqmgabb.common.model.factory.DFSMazeFactory;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Cell;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;
import fr.sae2026.s4.ajqmgabb.common.network.BombExplodeMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameOverMessage;
import fr.sae2026.s4.ajqmgabb.common.network.GameStateMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Test manuel de la boucle de jeu avec IA.
 * Lancer avec :
 *   mvn exec:java -pl server -Dexec.mainClass="fr.sae2026.s4.ajqmgabb.server.game.TestGameSession"
 *
 * Scénario :
 *   - 3 IA s'affrontent : Aggressive (id=1), Survival (id=2), Mixed (id=3).
 *   - La partie se termine dès qu'il reste 1 survivant (max 60s).
 *   - On vérifie les ~60 FPS et que la fin de partie est bien détectée.
 */
public class TestGameSession {

    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== Test boucle de jeu — 3 IA ===\n");

        // ------------------------------------------------------------------ //
        // 1. Génération du labyrinthe (3 spawns pour 3 IA)                    //
        // ------------------------------------------------------------------ //
        Maze maze = new DFSMazeFactory(42L).create(13, 13, 3);
        System.out.println("Carte 13x13 générée :");
        System.out.println(maze);

        List<Cell> spawns = maze.getSpawnPoints();
        if (spawns.size() < 3) {
            System.out.println("ECHEC — pas assez de spawns : " + spawns.size());
            return;
        }

        // ------------------------------------------------------------------ //
        // 2. Joueurs IA — chacun sur son spawn                                //
        // ------------------------------------------------------------------ //
        Player p1 = new Player(1, spawns.get(0).getX(), spawns.get(0).getY());
        Player p2 = new Player(2, spawns.get(1).getX(), spawns.get(1).getY());
        Player p3 = new Player(3, spawns.get(2).getX(), spawns.get(2).getY());

        AIPlayer ai1 = new AIPlayer(new AggressiveStrategy(), p1);
        AIPlayer ai2 = new AIPlayer(new SurvivalStrategy(),   p2);
        AIPlayer ai3 = new AIPlayer(new MixedStrategy(),      p3);

        List<Player>   allPlayers = List.of(p1, p2, p3);
        List<AIPlayer> aiPlayers  = List.of(ai1, ai2, ai3);

        System.out.printf("IA 1 (Aggressive) spawn : (%d,%d)%n", p1.getX(), p1.getY());
        System.out.printf("IA 2 (Survival)   spawn : (%d,%d)%n", p2.getX(), p2.getY());
        System.out.printf("IA 3 (Mixed)      spawn : (%d,%d)%n%n", p3.getX(), p3.getY());

        // ------------------------------------------------------------------ //
        // 3. Lobby fictif : broadcast imprime au lieu d'envoyer sur le réseau //
        // ------------------------------------------------------------------ //
        AtomicInteger tickCount = new AtomicInteger(0);
        AtomicBoolean gameEnded = new AtomicBoolean(false);
        long startTimeMs        = System.currentTimeMillis();

        Lobby lobby = new Lobby("test-id", "Partie IA") {
            @Override
            public void broadcast(Message msg) {
                switch (msg.getType()) {

                    case GAME_STATE -> {
                        int n = tickCount.incrementAndGet();
                        if (n % 60 == 0) {
                            GameStateMessage gs = (GameStateMessage) msg;
                            long elapsed = System.currentTimeMillis() - startTimeMs;
                            System.out.printf("[t=%.1fs | tick %d] ", elapsed / 1000.0, n);
                            for (GameStateMessage.PlayerState ps : gs.getPlayers()) {
                                String tag = switch (ps.id()) {
                                    case 1 -> "Aggr";
                                    case 2 -> "Surv";
                                    case 3 -> "Mixd";
                                    default -> "J" + ps.id();
                                };
                                System.out.printf("%s(%d,%d) HP=%d%s  ",
                                        tag, ps.x(), ps.y(), ps.hp(),
                                        ps.alive() ? "" : " MORT");
                            }
                            System.out.printf("| bombes : %d%n", gs.getBombs().length);
                        }
                    }

                    case BOMB_EXPLODE -> {
                        BombExplodeMessage bm = (BombExplodeMessage) msg;
                        int[] cells = bm.getAffectedCells();
                        System.out.printf("%n[BOMBE %d EXPLOSE] %d cellules : ",
                                bm.getBombId(), cells.length / 2);
                        for (int i = 0; i < cells.length; i += 2)
                            System.out.printf("(%d,%d) ", cells[i], cells[i + 1]);
                        System.out.println();
                    }

                    case PLAYER_DEATH ->
                            System.out.println("[MORT] Un joueur est éliminé");

                    case GAME_OVER -> {
                        GameOverMessage gom = (GameOverMessage) msg;
                        long elapsed = System.currentTimeMillis() - startTimeMs;
                        System.out.printf("%n[FIN à t=%.1fs] Vainqueur : %s (id=%d)%n",
                                elapsed / 1000.0, gom.getWinnerPseudo(), gom.getWinnerId());
                        gameEnded.set(true);
                    }

                    default -> {}
                }
            }
        };

        // ------------------------------------------------------------------ //
        // 4. Créer et démarrer la session avec les IA                         //
        // ------------------------------------------------------------------ //
        GameSession session = new GameSession(lobby, maze, allPlayers, new HashMap<>(), aiPlayers);
        session.start();
        System.out.println("Session démarrée — les IA jouent seules.\n");

        // ------------------------------------------------------------------ //
        // 5. Attendre la fin (max 60 s)                                       //
        // ------------------------------------------------------------------ //
        session.join(60_000);

        // ------------------------------------------------------------------ //
        // 6. Bilan                                                             //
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