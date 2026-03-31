package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

/**
 * Structure Union-Find avec compression de chemin et union par rang.
 * Utilisée par RandomMergeMazeFactory pour savoir si deux cellules
 * appartiennent déjà à la même région.
 */
public class UnionFind {

    private final int[] parent;
    private final int[] rank;

    public UnionFind(int size) {
        parent = new int[size];
        rank = new int[size];
        for (int i = 0; i < size; i++)
            parent[i] = i;
    }

    /** Trouve la racine de i avec compression de chemin. */
    public int find(int i) {
        if (parent[i] != i)
            parent[i] = find(parent[i]);
        return parent[i];
    }

    /** Fusionne les deux régions. Retourne false si déjà connectés. */
    public boolean union(int a, int b) {
        int ra = find(a), rb = find(b);
        if (ra == rb) return false;
        if (rank[ra] < rank[rb]) { int tmp = ra; ra = rb; rb = tmp; }
        parent[rb] = ra;
        if (rank[ra] == rank[rb]) rank[ra]++;
        return true;
    }

    public boolean connected(int a, int b) {
        return find(a) == find(b);
    }
}