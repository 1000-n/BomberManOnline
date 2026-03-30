package fr.sae2026.s4.ajqmgabb.common.logger;

/**
 * Maillon de la chaîne de responsabilité pour la gestion des logs.
 * Chaque handler traite (ou délègue) les entrées de log selon son niveau minimum.
 *
 * Pattern : Chaîne de responsabilité (Chain of Responsibility)
 */
public abstract class LogHandler {

    private LogHandler next;
    private final LogLevel minLevel;

    protected LogHandler(LogLevel minLevel) {
        this.minLevel = minLevel;
    }

    /** Définit le maillon suivant dans la chaîne. Retourne {@code this} pour le chaînage. */
    public LogHandler setNext(LogHandler next) {
        this.next = next;
        return next;
    }

    /** Point d'entrée : traite si le niveau est suffisant, puis délègue au suivant. */
    public final void handle(LogLevel level, String message) {
        if (level.getSeverity() >= minLevel.getSeverity()) {
            write(level, message);
        }
        if (next != null) {
            next.handle(level, message);
        }
    }

    /** Traitement concret du log — à implémenter par les sous-classes. */
    protected abstract void write(LogLevel level, String message);
}
