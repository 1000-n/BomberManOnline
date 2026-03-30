package fr.sae2026.s4.ajqmgabb.common.utils.logger;

import java.time.LocalDateTime;

public class ConsoleHandler extends LogHandler {
    @Override
    protected void process(String message, boolean isCritical) {
        String timestamp = LocalDateTime.now().format(formatter);
        String level = isCritical ? "ERROR" : "INFO";
        System.out.println(String.format("[%s] [%s] %s", timestamp, level, message));
    }
}