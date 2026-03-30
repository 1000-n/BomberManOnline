package fr.sae2026.s4.ajqmgabb.common;

/**
 * Constantes de configuration partagées entre client et serveur.
 */
public final class GameConfig {

    private GameConfig() {}

    public static final int SERVER_PORT    = 8080;
    public static final String SERVER_HOST = "localhost";

    public static final int DEFAULT_HP           = 3;
    public static final int DEFAULT_MAX_BOMBS    = 3;
    public static final int DEFAULT_EXPLOSION_RADIUS = 2;
    public static final long DEFAULT_FUSE_MS     = 3000L;   // 3 secondes
    public static final long EXPLOSION_DURATION_MS = 500L;

    public static final int DEFAULT_MAZE_COLS = 13;  // colonnes logiques
    public static final int DEFAULT_MAZE_ROWS = 11;  // lignes logiques
    public static final int CELL_SIZE_PX      = 48;  // taille d'une case en pixels
}
