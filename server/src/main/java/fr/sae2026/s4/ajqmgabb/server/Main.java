package fr.sae2026.s4.ajqmgabb.server;

import fr.sae2026.s4.ajqmgabb.server.network.BombermanServer;

public class Main {

    private static final int DEFAULT_PORT = 5555;

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        new BombermanServer(port).start();
    }
}