package fr.sae2026.s4.ajqmgabb.common.logger;

/**
 * Logger global de l'application.
 *
 * <p>Patterns utilisés :</p>
 * <ul>
 *   <li><b>Singleton</b> : une seule instance partagée, thread-safe.</li>
 *   <li><b>Chaîne de responsabilité</b> : les messages traversent une chaîne
 *       de {@link LogHandler} (console → fichier).</li>
 * </ul>
 *
 * <p>Usage :</p>
 * <pre>{@code
 * Logger.getInstance().info("Serveur démarré sur le port 8080");
 * Logger.getInstance().error("Connexion perdue : " + e.getMessage());
 * }</pre>
 */
public class Logger {

    private static volatile Logger instance;
    private final LogHandler chain;

    private Logger() {
        // Construction de la chaîne : console → fichier
        ConsoleLogHandler console = new ConsoleLogHandler();
        FileLogHandler file = new FileLogHandler("bomberman.log");
        console.setNext(file);
        this.chain = console;
    }

    /** Retourne l'instance unique (double-checked locking). */
    public static Logger getInstance() {
        if (instance == null) {
            synchronized (Logger.class) {
                if (instance == null) {
                    instance = new Logger();
                }
            }
        }
        return instance;
    }

    public void debug(String message)   { chain.handle(LogLevel.DEBUG,   message); }
    public void info(String message)    { chain.handle(LogLevel.INFO,    message); }
    public void warning(String message) { chain.handle(LogLevel.WARNING, message); }
    public void error(String message)   { chain.handle(LogLevel.ERROR,   message); }
}
