package fr.sae2026.s4.ajqmgabb.common.model.ai;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.function.LongPredicate;

public abstract class AbstractAIStrategy implements AIStrategy {

    protected static final List<Action> MOVES = List.of(
            Action.MOVE_UP, Action.MOVE_DOWN, Action.MOVE_LEFT, Action.MOVE_RIGHT);

    protected static final Random RNG = new Random();

    // -----------------------------------------------------------------------
    // Template Method — impose la structure commune à toutes les stratégies
    // -----------------------------------------------------------------------

    private Action lastMove = Action.IDLE;

    @Override
    public final Action computeAction(Player self, GameState state) {
        if (isInDanger(self, state)) {
            Action action = handleDanger(self, state);
            lastMove = action;
            return action;
        }
        Action action = handleNormal(self, state);
        if (action == Action.IDLE && !state.getEnemies(self).isEmpty()) {
            action = approachNearestOrRandom(self, state);
        }
        action = breakReversal(action, self, state);
        lastMove = action;
        return action;
    }

    /**
     * Évite les oscillations : si l'action choisie est le demi-tour exact du dernier
     * mouvement, tente une direction alternative libre (choisie aléatoirement).
     * Autorise quand même le demi-tour si l'IA est dans un cul-de-sac.
     */
    private Action breakReversal(Action action, Player self, GameState state) {
        if (!isMove(action) || !isMove(lastMove)) return action;
        if (action != opposite(lastMove)) return action;
        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);
        for (Action alt : dirs) {
            if (alt != action && canMove(self, alt, state)) return alt;
        }
        return action; // cul-de-sac : demi-tour forcé
    }

    private static boolean isMove(Action a) {
        return a == Action.MOVE_UP || a == Action.MOVE_DOWN
                || a == Action.MOVE_LEFT || a == Action.MOVE_RIGHT;
    }

    private static Action opposite(Action a) {
        return switch (a) {
            case MOVE_UP    -> Action.MOVE_DOWN;
            case MOVE_DOWN  -> Action.MOVE_UP;
            case MOVE_LEFT  -> Action.MOVE_RIGHT;
            case MOVE_RIGHT -> Action.MOVE_LEFT;
            default         -> Action.IDLE;
        };
    }

    /**
     * Fallback : tente de s'approcher de l'ennemi le plus proche via BFS.
     * Si le chemin est bloqué, prend une direction libre au hasard.
     * Évite que l'IA reste figée à un point d'équilibre.
     */
    private Action approachNearestOrRandom(Player self, GameState state) {
        Player target = nearest(self, state.getEnemies(self));
        if (target != null) {
            Action a = bfsToward(self, target.getX(), target.getY(), state);
            if (a != Action.IDLE) return a;
        }
        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);
        for (Action a : dirs) {
            if (canMove(self, a, state)) return a;
        }
        return Action.IDLE;
    }

    /** Appelé quand une bombe menace le joueur. Par défaut : BFS vers la case sûre la plus proche. */
    protected Action handleDanger(Player self, GameState state) {
        return fleeBombs(self, state);
    }

    /** Appelé quand la situation est calme. */
    protected abstract Action handleNormal(Player self, GameState state);

    // -----------------------------------------------------------------------
    // BFS — deux primitives réutilisées partout
    // -----------------------------------------------------------------------

    /** Prédicat de franchissabilité — utilisé comme lambda dans les appels BFS. */
    @FunctionalInterface
    protected interface Passable { boolean test(int x, int y); }

    /**
     * BFS depuis la position de {@code self}.
     * Retourne la première action vers la plus proche cellule satisfaisant
     * {@code goal} (ordre BFS = distance croissante). Retourne IDLE si introuvable.
     * La cellule de départ elle-même ne peut pas être la cible.
     */
    protected Action bfsFind(Player self, Passable passable, LongPredicate goal) {
        int sx = self.getX(), sy = self.getY();
        Map<Long, Action> firstAction = new HashMap<>();
        Queue<long[]> queue = new ArrayDeque<>();
        long startKey = encode(sx, sy);
        firstAction.put(startKey, Action.IDLE);
        queue.add(new long[]{sx, sy});

        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);

        while (!queue.isEmpty()) {
            long[] cur = queue.poll();
            int cx = (int) cur[0], cy = (int) cur[1];
            long curKey = encode(cx, cy);

            if (curKey != startKey && goal.test(curKey)) {
                return firstAction.get(curKey);
            }

            Action inherited = firstAction.get(curKey);
            for (Action dir : dirs) {
                int[] d = delta(dir);
                int nx = cx + d[0];
                int ny = cy + d[1];
                long key = encode(nx, ny);
                if (!firstAction.containsKey(key) && passable.test(nx, ny)) {
                    firstAction.put(key, cx == sx && cy == sy ? dir : inherited);
                    queue.add(new long[]{nx, ny});
                }
            }
        }
        return Action.IDLE;
    }

    /**
     * BFS complet depuis la position de {@code self}.
     * Retourne toutes les cellules atteignables avec la première action pour y parvenir.
     * La cellule de départ est incluse avec la valeur sentinelle {@code IDLE}.
     */
    protected Map<Long, Action> bfsMap(Player self, Passable passable) {
        int sx = self.getX(), sy = self.getY();
        Map<Long, Action> firstAction = new HashMap<>();
        Queue<long[]> queue = new ArrayDeque<>();
        firstAction.put(encode(sx, sy), Action.IDLE);
        queue.add(new long[]{sx, sy});

        List<Action> dirs = new ArrayList<>(MOVES);
        Collections.shuffle(dirs, RNG);

        while (!queue.isEmpty()) {
            long[] cur = queue.poll();
            int cx = (int) cur[0], cy = (int) cur[1];
            Action inherited = firstAction.get(encode(cx, cy));
            for (Action dir : dirs) {
                int[] d = delta(dir);
                int nx = cx + d[0];
                int ny = cy + d[1];
                long key = encode(nx, ny);
                if (!firstAction.containsKey(key) && passable.test(nx, ny)) {
                    firstAction.put(key, cx == sx && cy == sy ? dir : inherited);
                    queue.add(new long[]{nx, ny});
                }
            }
        }
        return firstAction;
    }

    // -----------------------------------------------------------------------
    // Déplacement — utilisent BFS
    // -----------------------------------------------------------------------

    /**
     * Première action vers (toX, toY) via BFS.
     * Cases intermédiaires : collision joueur respectée.
     * Case cible : collision ignorée (pour pouvoir rejoindre un ennemi).
     */
    protected Action bfsToward(Player self, int toX, int toY, GameState state) {
        if (self.getX() == toX && self.getY() == toY) return Action.IDLE;
        long targetKey = encode(toX, toY);
        return bfsFind(self,
                (x, y) -> (x == toX && y == toY) ? state.isPassable(x, y) : state.isPassable(x, y, self),
                key -> key == targetKey);
    }

    /** Première action vers la case sûre la plus proche (BFS, respecte collisions). */
    protected Action fleeBombs(Player self, GameState state) {
        return bfsFind(self,
                (x, y) -> state.isPassable(x, y, self),
                key -> !isCellInDanger(decodeX(key), decodeY(key), state));
    }

    /**
     * Première action vers la cellule <em>la plus éloignée</em> de {@code enemy}
     * parmi toutes les cellules atteignables (BFS complet + maximum).
     * Bien meilleur que le greedy 1-pas dans les labyrinthes en couloirs.
     */
    protected Action moveAwayFrom(Player self, Player enemy, GameState state) {
        Map<Long, Action> map = bfsMap(self, (x, y) -> state.isPassable(x, y, self));
        List<Action> bestActions = new ArrayList<>();
        int bestDist = Integer.MIN_VALUE;
        for (Map.Entry<Long, Action> entry : map.entrySet()) {
            if (entry.getValue() == Action.IDLE) continue; // cellule de départ
            int cx = decodeX(entry.getKey());
            int cy = decodeY(entry.getKey());
            int dist = Math.abs(cx - enemy.getX()) + Math.abs(cy - enemy.getY());
            if (dist > bestDist)       { bestDist = dist; bestActions.clear(); bestActions.add(entry.getValue()); }
            else if (dist == bestDist) { bestActions.add(entry.getValue()); }
        }
        return bestActions.isEmpty() ? Action.IDLE : bestActions.get(RNG.nextInt(bestActions.size()));
    }

    // -----------------------------------------------------------------------
    // Primitives partagées
    // -----------------------------------------------------------------------

    protected boolean isInDanger(Player self, GameState state) {
        return isCellInDanger(self.getX(), self.getY(), state);
    }

    protected boolean isCellInDanger(int x, int y, GameState state) {
        for (GameState.BombInfo bomb : state.getActiveBombs()) {
            int dist = Math.abs(x - bomb.x()) + Math.abs(y - bomb.y());
            if (dist <= bomb.range()) return true;
        }
        return false;
    }

    protected Player nearest(Player self, List<Player> enemies) {
        return enemies.stream()
                .min(Comparator.comparingInt(e -> manhattan(self, e)))
                .orElse(null);
    }

    protected boolean canMove(Player self, Action action, GameState state) {
        int[] d = delta(action);
        return state.isPassable(self.getX() + d[0], self.getY() + d[1], self);
    }

    /**
     * Vérifie si {@code enemy} est en ligne de mire directe de {@code self} :
     * même ligne ou colonne, aucun mur entre eux, distance ≤ portée de bombe.
     */
    protected boolean hasLineOfSight(Player self, Player enemy, GameState state) {
        if (self.getY() == enemy.getY()) {
            int dist = Math.abs(self.getX() - enemy.getX());
            if (dist > self.getBombRange()) return false;
            int minX = Math.min(self.getX(), enemy.getX());
            int maxX = Math.max(self.getX(), enemy.getX());
            for (int x = minX + 1; x < maxX; x++) {
                if (!state.isPassable(x, self.getY())) return false;
            }
            return true;
        }
        if (self.getX() == enemy.getX()) {
            int dist = Math.abs(self.getY() - enemy.getY());
            if (dist > self.getBombRange()) return false;
            int minY = Math.min(self.getY(), enemy.getY());
            int maxY = Math.max(self.getY(), enemy.getY());
            for (int y = minY + 1; y < maxY; y++) {
                if (!state.isPassable(self.getX(), y)) return false;
            }
            return true;
        }
        return false;
    }

    /**
     * Vérifie s'il existe une case accessible depuis {@code self} hors de portée
     * d'une bombe posée à sa position actuelle. À appeler avant de poser une bombe.
     */
    protected boolean canEscapeOwnBomb(Player self, GameState state) {
        int sx = self.getX(), sy = self.getY();
        int range = self.getBombRange();
        return bfsFind(self,
                (x, y) -> state.isPassable(x, y, self),
                key -> Math.abs(decodeX(key) - sx) + Math.abs(decodeY(key) - sy) > range
        ) != Action.IDLE;
    }

    // -----------------------------------------------------------------------
    // Utilitaires de base
    // -----------------------------------------------------------------------

    protected int manhattan(Player a, Player b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
    }

    protected int[] delta(Action action) {
        return switch (action) {
            case MOVE_UP    -> new int[]{0, -1};
            case MOVE_DOWN  -> new int[]{0,  1};
            case MOVE_LEFT  -> new int[]{-1, 0};
            case MOVE_RIGHT -> new int[]{1,  0};
            default         -> new int[]{0,  0};
        };
    }

    protected static long encode(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    private static int decodeX(long key) { return (int)(key >> 32); }
    private static int decodeY(long key) { return (int) key; }
}
