package fr.sae2026.s4.ajqmgabb.server.lobby;

public enum LobbyState {
    WAITING,   // En attente de joueurs
    STARTING,  // Tous prêts — attente des ACK GAME_INIT
    IN_GAME    // Partie en cours
}