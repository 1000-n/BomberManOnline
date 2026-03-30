package fr.sae2026.s4.ajqmgabb.server.lobby;

public enum LobbyState {
    PENDING,   // en attente de joueurs
    COUNTDOWN, // compte à rebours lancé
    STARTED,   // partie en cours
    FINISHED   // partie terminée
}
