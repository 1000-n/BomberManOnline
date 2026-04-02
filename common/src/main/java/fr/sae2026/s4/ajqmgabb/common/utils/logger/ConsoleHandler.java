package fr.sae2026.s4.ajqmgabb.common.utils.logger;

import java.time.LocalDateTime;

/**
 * Log handler that prints messages to the standard console output.
 * <p>
 * Part of the <b>Chain of Responsibility</b> pattern used by the logger.
 * Each message is prefixed with a timestamp and a severity level:
 * {@code INFO} for regular messages, {@code ERROR} for critical ones.
 * </p>
 */
public class ConsoleHandler extends LogHandler {

    /**
     * Formats and prints the log message to {@link System#out}.
     *
     * @param message    the message to log
     * @param isCritical {@code true} if the message should be logged at ERROR level
     */
    @Override
    protected void process(String message, boolean isCritical) {
        String timestamp = LocalDateTime.now().format(formatter);
        String level = isCritical ? "ERROR" : "INFO";
        System.out.println(String.format("[%s] [%s] %s", timestamp, level, message));
    }
}