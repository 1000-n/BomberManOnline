package fr.sae2026.s4.ajqmgabb.common.utils.logger;

/**
 * Application-wide logger combining the <b>Singleton</b> and <b>Chain of Responsibility</b> patterns.
 * <p>
 * A single instance is shared across the entire application and routes log messages
 * through a handler chain: {@link ConsoleHandler} → {@link FileHandler}.
 * Regular messages are printed to the console only; critical messages are printed
 * to the console and also persisted to the log file.
 * </p>
 */
public class Logger {

    /** The single instance of this logger. */
    private static Logger instance;

    /** The first handler in the chain of responsibility. */
    private final LogHandler chain;

    /**
     * Private constructor — builds the handler chain.
     * The console handler is set as the entry point and delegates to the file handler.
     */
    private Logger() {
        LogHandler console = new ConsoleHandler();
        LogHandler file = new FileHandler();
        console.setNext(file);
        this.chain = console;
    }

    /**
     * Returns the unique instance of the logger, creating it if necessary.
     * Thread-safe via {@code synchronized}.
     *
     * @return the singleton {@code Logger} instance
     */
    public static synchronized Logger getInstance() {
        if (instance == null) {
            instance = new Logger();
        }
        return instance;
    }

    /**
     * Logs an informational message.
     * The message is printed to the console only.
     *
     * @param message the message to log
     */
    public void info(String message) {
        chain.handle(message, false);
    }

    /**
     * Logs a critical error message.
     * The message is printed to the console and persisted to the log file.
     *
     * @param message the error message to log
     */
    public void error(String message) {
        chain.handle(message, true);
    }
}