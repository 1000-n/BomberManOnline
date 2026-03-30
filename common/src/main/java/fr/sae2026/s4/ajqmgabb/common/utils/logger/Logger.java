package fr.sae2026.s4.ajqmgabb.common.utils.logger;

public class Logger {
    private static Logger instance;
    private final LogHandler chain;

    private Logger() {
        LogHandler console = new ConsoleHandler();
        LogHandler file = new FileHandler();

        console.setNext(file);
        this.chain = console;
    }

    public static synchronized Logger getInstance() {
        if (instance == null) {
            instance = new Logger();
        }
        return instance;
    }

    public void info(String message) {
        chain.handle(message, false);
    }

    public void error(String message) {
        chain.handle(message, true);
    }
}