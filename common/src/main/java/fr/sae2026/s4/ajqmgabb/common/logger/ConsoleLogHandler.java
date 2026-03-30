package fr.sae2026.s4.ajqmgabb.common.logger;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Handler qui affiche les logs sur la sortie standard (console).
 * Maillon 1 de la chaîne de responsabilité.
 */
public class ConsoleLogHandler extends LogHandler {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public ConsoleLogHandler() {
        super(LogLevel.DEBUG);  // affiche tout
    }

    @Override
    protected void write(LogLevel level, String message) {
        String time = LocalTime.now().format(TIME_FMT);
        System.out.printf("[%s] [%s] %s%n", time, level, message);
    }
}
