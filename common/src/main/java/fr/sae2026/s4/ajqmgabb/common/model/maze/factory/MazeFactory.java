package fr.sae2026.s4.ajqmgabb.common.model.maze.factory;

import fr.sae2026.s4.ajqmgabb.common.model.maze.Maze;

public class MazeFactory {

    /**
     * Crée et retourne un labyrinthe en utilisant l'algorithme spécifié.
     */
    public static Maze createMaze(int width, int height, int playerCount, GenerationAlgorithm algo) {
        MazeGenerator generator;

        // Le switch permet de choisir la bonne "stratégie" d'instanciation
        switch (algo) {
            case DFS:
                generator = new DFSMazeGenerator();
                break;
            case RANDOM_MERGE:
                generator = new RandomMergeMazeGenerator();
                break;
            case PRIM:
                generator = new PrimMazeGenerator();
                break;
            case RECURSIVE_DIVISION:
                generator = new RecursiveDivisionMazeGenerator();
                break;
            default:
                throw new IllegalArgumentException("Algorithme de génération inconnu : " + algo);
        }

        // On délègue la création réelle au générateur choisi
        return generator.create(width, height, playerCount);
    }
}
