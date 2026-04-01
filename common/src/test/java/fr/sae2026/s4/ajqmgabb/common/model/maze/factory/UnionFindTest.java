package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UnionFindTest {

    // -----------------------------------------------------------------------
    // Initialisation
    // -----------------------------------------------------------------------

    @Test
    void initiallyEachElementIsItsOwnRoot() {
        UnionFind uf = new UnionFind(5);
        for (int i = 0; i < 5; i++)
            assertEquals(i, uf.find(i));
    }

    @Test
    void initiallyNoElementsAreConnected() {
        UnionFind uf = new UnionFind(4);
        assertFalse(uf.connected(0, 1));
        assertFalse(uf.connected(1, 2));
        assertFalse(uf.connected(0, 3));
    }

    // -----------------------------------------------------------------------
    // union
    // -----------------------------------------------------------------------

    @Test
    void unionTwoElementsMakesThemConnected() {
        UnionFind uf = new UnionFind(5);
        uf.union(0, 1);
        assertTrue(uf.connected(0, 1));
    }

    @Test
    void unionReturnsTrueForNewConnection() {
        UnionFind uf = new UnionFind(5);
        assertTrue(uf.union(2, 3));
    }

    @Test
    void unionReturnsFalseForAlreadyConnected() {
        UnionFind uf = new UnionFind(5);
        uf.union(0, 1);
        assertFalse(uf.union(0, 1)); // déjà connectés
    }

    @Test
    void unionReturnsFalseForSameElement() {
        UnionFind uf = new UnionFind(5);
        assertFalse(uf.union(2, 2));
    }

    // -----------------------------------------------------------------------
    // Transitivité
    // -----------------------------------------------------------------------

    @Test
    void connectedIsTransitive() {
        UnionFind uf = new UnionFind(6);
        uf.union(0, 1);
        uf.union(1, 2);
        assertTrue(uf.connected(0, 2));
    }

    @Test
    void connectedIsSymmetric() {
        UnionFind uf = new UnionFind(4);
        uf.union(0, 3);
        assertTrue(uf.connected(0, 3));
        assertTrue(uf.connected(3, 0));
    }

    @Test
    void nonConnectedComponentsStayIsolated() {
        UnionFind uf = new UnionFind(6);
        uf.union(0, 1);
        uf.union(2, 3);
        assertFalse(uf.connected(0, 2));
        assertFalse(uf.connected(1, 3));
    }

    // -----------------------------------------------------------------------
    // Composantes
    // -----------------------------------------------------------------------

    @Test
    void mergingAllElementsIntoOneComponent() {
        UnionFind uf = new UnionFind(5);
        uf.union(0, 1);
        uf.union(1, 2);
        uf.union(2, 3);
        uf.union(3, 4);
        for (int i = 0; i < 5; i++)
            for (int j = 0; j < 5; j++)
                assertTrue(uf.connected(i, j), i + " et " + j + " doivent être connectés");
    }

    @Test
    void findReturnsSameRootForConnectedElements() {
        UnionFind uf = new UnionFind(6);
        uf.union(0, 1);
        uf.union(1, 2);
        assertEquals(uf.find(0), uf.find(2));
    }

    @Test
    void findReturnsDifferentRootsForDisconnectedElements() {
        UnionFind uf = new UnionFind(4);
        uf.union(0, 1);
        assertNotEquals(uf.find(0), uf.find(2));
    }

    // -----------------------------------------------------------------------
    // Compression de chemin (indirect : l'union de nombreux éléments
    // doit rester cohérente sans stack overflow)
    // -----------------------------------------------------------------------

    @Test
    void pathCompressionHandlesLongChains() {
        int n = 1000;
        UnionFind uf = new UnionFind(n);
        for (int i = 0; i < n - 1; i++) uf.union(i, i + 1);
        assertTrue(uf.connected(0, n - 1));
    }

    @Test
    void unionByRankKeepsTreeFlat() {
        // Après union par rang, find(i) ne doit pas boucler indéfiniment
        UnionFind uf = new UnionFind(8);
        uf.union(0, 1); uf.union(2, 3); uf.union(4, 5); uf.union(6, 7);
        uf.union(0, 2); uf.union(4, 6);
        uf.union(0, 4);
        // Tous dans la même composante
        for (int i = 0; i < 8; i++)
            assertEquals(uf.find(0), uf.find(i));
    }
}
