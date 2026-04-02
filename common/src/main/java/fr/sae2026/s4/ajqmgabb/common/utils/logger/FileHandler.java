package fr.sae2026.s4.ajqmgabb.common.utils.logger;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * Log handler that appends critical messages to a log file.
 * <p>
 * Part of the <b>Chain of Responsibility</b> pattern used by the logger.
 * Only messages flagged as critical are written to the file — regular
 * informational messages are ignored by this handler.
 * </p>
 */
public class FileHandler extends LogHandler {

    /** Path of the log file where critical messages are persisted. */
    private final String fileName = "bomberman_logs.txt";

    /**
     * Appends the message to the log file if it is critical.
     * The file is opened in append mode so previous entries are preserved.
     * If the write fails, the error is reported to {@link System#err}.
     *
     * @param message    the message to log
     * @param isCritical {@code true} if the message should be written to the file
     */
    @Override
    protected void process(String message, boolean isCritical) {
        if (isCritical) {
            try (PrintWriter out = new PrintWriter(new FileWriter(fileName, true))) {
                String timestamp = java.time.LocalDateTime.now().format(formatter);
                out.println(String.format("[%s] [CRITICAL] %s", timestamp, message));
            } catch (IOException e) {
                System.err.println("Failed to write to log file: " + e.getMessage());
            }
        }
    }
}