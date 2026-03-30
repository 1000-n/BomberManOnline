package fr.sae2026.s4.ajqmgabb.common.logger;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Handler qui écrit les logs importants dans un fichier.
 * Maillon 2 de la chaîne de responsabilité (ne traite que WARNING et ERROR).
 */
public class FileLogHandler extends LogHandler {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final String filePath;

    public FileLogHandler(String filePath) {
        super(LogLevel.WARNING);  // écrit uniquement les niveaux >= WARNING
        this.filePath = filePath;
    }

    @Override
    protected void write(LogLevel level, String message) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath, true))) {
            String dt = LocalDateTime.now().format(DT_FMT);
            pw.printf("[%s] [%s] %s%n", dt, level, message);
        } catch (IOException e) {
            System.err.println("FileLogHandler : impossible d'écrire dans " + filePath + " — " + e.getMessage());
        }
    }
}
