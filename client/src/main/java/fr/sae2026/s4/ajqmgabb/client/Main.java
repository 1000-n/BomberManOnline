package fr.sae2026.s4.ajqmgabb.client;

// Launcher séparé de App pour éviter le problème de classpath JavaFX avec exec:java
public class Main {
    public static void main(String[] args) {
        App.launch(App.class, args);
    }
}