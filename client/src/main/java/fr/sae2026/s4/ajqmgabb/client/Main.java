package fr.sae2026.s4.ajqmgabb.client;

/**
 * The static entry point for the entire client application.
 * <p>
 * <b>Pedagogical Note - The "Hidden Main" Workaround:</b>
 * In modern Java (specifically since Java 11 and the decoupling of JavaFX), if the
 * class containing the {@code main} method extends {@code javafx.application.Application},
 * the Java Launcher will check for the JavaFX runtime on the module path. If it's missing
 * (as is common in Maven projects using the {@code exec-maven-plugin}), the app will crash.
 * <p>
 * By creating this separate {@code Main} class that does <b>not</b> extend Application,
 * we bypass this check and allow the JVM to start normally. This class then manually
 * triggers the JavaFX lifecycle by calling {@code App.launch()}.
 *
 */
public class Main {

    /**
     * Standard JVM entry point.
     * * @param args Command-line arguments passed to the application.
     */
    public static void main(String[] args) {
        // Delegates the startup to the actual JavaFX App class.
        App.launch(App.class, args);
    }
}