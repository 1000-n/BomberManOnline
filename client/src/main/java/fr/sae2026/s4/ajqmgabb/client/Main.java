package fr.sae2026.s4.ajqmgabb.client;

/**
 * Classe de lancement séparée de {@link App}.
 * Nécessaire car JavaFX peut lever une exception si la classe principale
 * étend {@link javafx.application.Application} sans module-info.
 */
public class Main {
    public static void main(String[] args) {
        App.main(args);
    }
}
