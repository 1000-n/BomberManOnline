package fr.sae2026.s4.ajqmgabb.common.model.entity;

import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.DFSMazeGenerator;
import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

import java.util.ArrayList;
import java.util.List;

public class GameDemo {

    public static void main(String[] args) {
        Maze maze = new DFSMazeGenerator(42).create(11, 11, 4);
        System.out.println("=== Labyrinthe ===");
        System.out.println(maze);

        Player p1 = new Player(1, 1, 1);
        System.out.println("=== Joueur créé ===");
        System.out.printf("  PV: %d/%d | Bombes dispo: %d/%d%n",
                p1.getHp(), p1.getMaxHp(), p1.getAvailableBombs(), p1.getMaxBombs());

        List<Bomb> bombs = new ArrayList<>();
        System.out.println("\n=== Déplacements ===");
        tryMove(p1, Direction.RIGHT, maze, bombs);
        tryMove(p1, Direction.DOWN,  maze, bombs);
        tryMove(p1, Direction.LEFT,  maze, bombs);
        System.out.printf("  Position finale: (%d,%d)%n", p1.getX(), p1.getY());

        long t0 = 0L;
        System.out.println("\n=== Bombes ===");
        Bomb b1 = p1.placeBomb(t0);
        bombs.add(b1);
        System.out.printf("  Bombe posée en (%d,%d) | Bombes restantes: %d%n",
                b1.getX(), b1.getY(), p1.getAvailableBombs());

        Player p2 = new Player(2, 1, 1, 3, 1, 2, 2000L);
        p2.placeBomb(t0);
        Bomb b3 = p2.placeBomb(t0);
        System.out.printf("  p2 deuxième bombe (maxBombs=1): %s%n",
                b3 == null ? "null (correct)" : "NON NULL (erreur)");

        System.out.println("\n=== Explosion (après 3000ms) ===");
        List<Player> players = new ArrayList<>();
        players.add(p1);
        long t1 = 3000L;
        Explosion exp = b1.update(t1, maze, players);
        System.out.printf("  Explosion produite: %s%n", exp != null ? "oui" : "non");
        if (exp != null) {
            System.out.printf("  Cellules touchées: %d%n", exp.getAffectedCells().size());
            System.out.printf("  Active à t=3200ms: %s%n", exp.isActive(3200L));
            System.out.printf("  Active à t=3600ms: %s%n", exp.isActive(3600L));
        }

        System.out.println("\n=== Dégâts ===");
        System.out.printf("  PV p1 avant: %d%n", p1.getHp());
        p1.takeDamage(1);
        System.out.printf("  PV après takeDamage(1): %d | en vie: %s%n", p1.getHp(), p1.isAlive());
        p1.takeDamage(10);
        System.out.printf("  PV après takeDamage(10): %d | en vie: %s%n", p1.getHp(), p1.isAlive());

        System.out.println("\n=== Recharge bombe ===");
        Player p3 = new Player(3, 1, 1, 3, 2, 2, 1000L);
        p3.placeBomb(t0);
        System.out.printf("  Bombes après pose: %d%n", p3.getAvailableBombs());
        p3.scheduleBombRecharge(t0);
        p3.update(500L);
        System.out.printf("  Bombes à t=500ms (pas encore): %d%n", p3.getAvailableBombs());
        p3.update(1100L);
        System.out.printf("  Bombes à t=1100ms (rechargé): %d%n", p3.getAvailableBombs());

        System.out.println("\n=== OK ===");
    }

    private static void tryMove(Player p, Direction dir, Maze maze, List<Bomb> bombs) {
        boolean ok = p.move(dir, maze, bombs);
        System.out.printf("  move(%s) -> %s | pos: (%d,%d)%n",
                dir, ok ? "OK" : "BLOQUÉ", p.getX(), p.getY());
    }
}
