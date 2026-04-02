package fr.sae2026.s4.ajqmgabb.common.utils.logger;

import java.time.format.DateTimeFormatter;

/**
 * Abstract base class for log handlers in the <b>Chain of Responsibility</b> pattern.
 * <p>
 * Each handler processes the log message via {@link #process}, then forwards it
 * to the next handler in the chain (if any). This allows multiple handlers
 * (e.g. console, file) to each react to the same message independently.
 * </p>
 */
public abstract class LogHandler {

    /** The next handler in the chain, or {@code null} if this is the last one. */
    protected LogHandler next;

    /** Shared timestamp formatter used by all handlers for consistent log formatting. */
    protected final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Sets the next handler in the chain.
     *
     * @param next the handler to delegate to after this one
     */
    public void setNext(LogHandler next) {
        this.next = next;
    }

    /**
     * Processes the message with this handler, then forwards it to the next handler in the chain.
     *
     * @param message    the message to log
     * @param isCritical {@code true} if the message represents a critical error
     */
    public void handle(String message, boolean isCritical) {
        process(message, isCritical);
        if (next != null) {
            next.handle(message, isCritical);
        }
    }

    /**
     * Handles the message according to this handler's specific output strategy
     * (e.g. console print, file write).
     *
     * @param message    the message to process
     * @param isCritical {@code true} if the message represents a critical error
     */
    protected abstract void process(String message, boolean isCritical);
}