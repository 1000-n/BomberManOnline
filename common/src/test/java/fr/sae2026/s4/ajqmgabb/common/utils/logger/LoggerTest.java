package fr.sae2026.s4.ajqmgabb.common.utils.logger;

import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LoggerTest {

    // -----------------------------------------------------------------------
    // Singleton
    // -----------------------------------------------------------------------

    @Test
    void getInstanceReturnsSameReference() {
        Logger a = Logger.getInstance();
        Logger b = Logger.getInstance();
        assertSame(a, b);
    }

    @Test
    void getInstanceIsNotNull() {
        assertNotNull(Logger.getInstance());
    }

    // -----------------------------------------------------------------------
    // info / error ne lèvent pas d'exception
    // -----------------------------------------------------------------------

    @Test
    void infoDoesNotThrow() {
        assertDoesNotThrow(() -> Logger.getInstance().info("test info message"));
    }

    @Test
    void errorDoesNotThrow() {
        assertDoesNotThrow(() -> Logger.getInstance().error("test error message"));
    }

    @Test
    void multipleCalls() {
        Logger log = Logger.getInstance();
        assertDoesNotThrow(() -> {
            log.info("msg1");
            log.error("msg2");
            log.info("msg3");
        });
    }

    // -----------------------------------------------------------------------
    // ConsoleHandler
    // -----------------------------------------------------------------------

    @Test
    void consoleHandlerOutputsInfoLevel() {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(captured));
        try {
            new ConsoleHandler().handle("hello-info", false);
        } finally {
            System.setOut(original);
        }
        String output = captured.toString();
        assertTrue(output.contains("[INFO]"),  "Le niveau INFO doit apparaître dans la sortie");
        assertTrue(output.contains("hello-info"), "Le message doit apparaître dans la sortie");
    }

    @Test
    void consoleHandlerOutputsErrorLevel() {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(captured));
        try {
            new ConsoleHandler().handle("hello-error", true);
        } finally {
            System.setOut(original);
        }
        String output = captured.toString();
        assertTrue(output.contains("[ERROR]"),    "Le niveau ERROR doit apparaître");
        assertTrue(output.contains("hello-error"), "Le message doit apparaître");
    }

    // -----------------------------------------------------------------------
    // FileHandler
    // -----------------------------------------------------------------------

    @Test
    void fileHandlerDoesNotWriteNonCritical() throws IOException {
        String marker = "NON_CRITICAL_" + System.currentTimeMillis();
        new FileHandler().handle(marker, false);

        Path logFile = Path.of("bomberman_logs.txt");
        if (Files.exists(logFile)) {
            String content = Files.readString(logFile);
            assertFalse(content.contains(marker),
                    "Les messages non-critiques ne doivent pas être écrits dans le fichier");
        }
        // Si le fichier n'existe pas, le test passe (rien n'a été écrit)
    }

    @Test
    void fileHandlerWritesCritical() throws IOException {
        String marker = "CRITICAL_" + System.currentTimeMillis();
        new FileHandler().handle(marker, true);

        Path logFile = Path.of("bomberman_logs.txt");
        assertTrue(Files.exists(logFile), "Le fichier de log doit exister après un message critique");
        String content = Files.readString(logFile);
        assertTrue(content.contains(marker),     "Le marqueur doit être dans le fichier");
        assertTrue(content.contains("[CRITICAL]"), "L'étiquette [CRITICAL] doit apparaître");
    }

    // -----------------------------------------------------------------------
    // LogHandler — chaîne de responsabilité
    // -----------------------------------------------------------------------

    @Test
    void logHandlerChainPropagatesMessage() {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(captured));
        try {
            ConsoleHandler first  = new ConsoleHandler();
            ConsoleHandler second = new ConsoleHandler();
            first.setNext(second);
            first.handle("chained-msg", false);
        } finally {
            System.setOut(original);
        }
        String out = captured.toString();
        // Le message doit apparaître 2 fois (premier + deuxième handler)
        int count = 0;
        int idx = 0;
        while ((idx = out.indexOf("chained-msg", idx)) != -1) {
            count++;
            idx++;
        }
        assertEquals(2, count, "La chaîne doit propager le message aux deux handlers");
    }

    @Test
    void logHandlerWithoutNextDoesNotThrow() {
        ConsoleHandler handler = new ConsoleHandler();
        // Pas de next défini → handle() ne doit pas lancer NullPointerException
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(captured));
        try {
            assertDoesNotThrow(() -> handler.handle("solo", false));
        } finally {
            System.setOut(original);
        }
    }

    @Test
    void setNextCanBeChanged() {
        ConsoleHandler a = new ConsoleHandler();
        ConsoleHandler b = new ConsoleHandler();
        // setNext ne doit pas lever d'exception
        assertDoesNotThrow(() -> {
            a.setNext(b);
            a.setNext(null); // enlever le prochain
        });
    }
}
