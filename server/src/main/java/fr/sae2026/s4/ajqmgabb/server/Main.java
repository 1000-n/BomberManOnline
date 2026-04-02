package fr.sae2026.s4.ajqmgabb.server;

import fr.sae2026.s4.ajqmgabb.server.network.BombermanServer;

/**
 * Entry point for the Bomberman server.
 * <p>
 * Parses an optional command-line port argument (defaults to {@value #DEFAULT_PORT})
 * and hands off control to {@link BombermanServer}.
 */
public class Main {

    private static final int DEFAULT_PORT = 5555;

    /**
     * Starts the server.
     *
     * @param args optional: {@code args[0]} overrides the default TCP port
     */
    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        new BombermanServer(port).start();
    }
}