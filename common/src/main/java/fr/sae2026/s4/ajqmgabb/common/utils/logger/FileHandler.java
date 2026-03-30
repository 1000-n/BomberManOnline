package fr.sae2026.s4.ajqmgabb.common.utils.logger;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class FileHandler extends LogHandler {
    private final String fileName = "bomberman_logs.txt";

    @Override
    protected void process(String message, boolean isCritical) {
        if (isCritical) {
            try (PrintWriter out = new PrintWriter(new FileWriter(fileName, true))) {
                String timestamp = java.time.LocalDateTime.now().format(formatter);
                out.println(String.format("[%s] [CRITICAL] %s", timestamp, message));
            } catch (IOException e) {
                System.err.println("Erreur d'écriture dans le fichier de log : " + e.getMessage());
            }
        }
    }
}