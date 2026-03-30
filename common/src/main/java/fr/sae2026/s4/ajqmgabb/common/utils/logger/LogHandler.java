package fr.sae2026.s4.ajqmgabb.common.utils.logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public abstract class LogHandler {
    protected LogHandler next;
    protected final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void setNext(LogHandler next) {
        this.next = next;
    }

    public void handle(String message, boolean isCritical) {
        process(message, isCritical);
        if (next != null) {
            next.handle(message, isCritical);
        }
    }

    protected abstract void process(String message, boolean isCritical);
}