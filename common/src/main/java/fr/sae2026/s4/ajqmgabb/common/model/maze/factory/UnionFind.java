package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

/**
 * Union-Find (disjoint set) data structure with path compression and union by rank.
 * <p>
 * Used by {@link RandomMergeMazeGenerator} to determine whether two cells
 * already belong to the same region, enabling Kruskal's maze generation algorithm.
 * </p>
 */
public class UnionFind {

    /** Parent array: {@code parent[i]} holds the parent of element {@code i}. */
    private final int[] parent;

    /** Rank array: used to keep the tree shallow during union operations. */
    private final int[] rank;

    /**
     * Initialises a Union-Find structure where each element is its own root.
     *
     * @param size the number of elements
     */
    public UnionFind(int size) {
        parent = new int[size];
        rank = new int[size];
        for (int i = 0; i < size; i++)
            parent[i] = i;
    }

    /**
     * Finds the root of the set containing {@code i}, applying path compression.
     * <p>
     * Path compression flattens the tree by making every visited node point
     * directly to the root, keeping future lookups near O(1).
     * </p>
     *
     * @param i the element to find
     * @return the root representative of the set containing {@code i}
     */
    public int find(int i) {
        if (parent[i] != i)
            parent[i] = find(parent[i]); // path compression: point directly to root
        return parent[i];
    }

    /**
     * Merges the sets containing {@code a} and {@code b} using union by rank.
     * <p>
     * The smaller-rank tree is attached under the larger-rank root to minimise tree height.
     * If both trees have equal rank, the rank of the new root is incremented.
     * </p>
     *
     * @param a the first element
     * @param b the second element
     * @return {@code true} if the two elements were in different sets and have been merged,
     *         {@code false} if they were already connected
     */
    public boolean union(int a, int b) {
        int ra = find(a), rb = find(b);
        if (ra == rb) return false; // already in the same set
        // Attach the lower-rank root under the higher-rank root
        if (rank[ra] < rank[rb]) { int tmp = ra; ra = rb; rb = tmp; }
        parent[rb] = ra;
        if (rank[ra] == rank[rb]) rank[ra]++; // equal ranks: increment the new root's rank
        return true;
    }

    /**
     * Returns whether {@code a} and {@code b} belong to the same set.
     *
     * @param a the first element
     * @param b the second element
     * @return {@code true} if both elements share the same root
     */
    public boolean connected(int a, int b) {
        return find(a) == find(b);
    }
}