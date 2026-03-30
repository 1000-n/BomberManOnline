package fr.sae2026.s4.ajqmgabb.server;

/**
 * Point d'entrée du serveur Bomberman.
 * Lancer avec : {@code mvn -pl server exec:java} ou le jar standalone.
 */
public class Main {
    public static void main(String[] args) {
        new Server().start();
    }
}
