package fr.sae2026.s4.ajqmgabb.common.network;

/**
 * Types de messages échangés entre client et serveur.
 * Chaque type est associé à une classe Message concrète.
 */
public enum MessageType {
    // --- Connexion / Lobby ---
    JOIN_LOBBY,       // client → serveur : rejoindre un salon
    LEAVE_LOBBY,      // client → serveur : quitter un salon
    LOBBY_LIST,       // serveur → client : liste des salons disponibles
    LOBBY_UPDATE,     // serveur → tous  : mise à jour d'un salon (nb joueurs)
    PLAYER_READY,     // client → serveur : le joueur est prêt / pas prêt
    LOBBY_COUNTDOWN,  // serveur → salon  : compte à rebours avant le début
    CHAT,             // client ↔ serveur : message de chat (salon ou partie)

    // --- Initialisation de partie ---
    GAME_INIT,        // serveur → client : état initial complet (carte, joueurs)
    GAME_INIT_ACK,    // client → serveur : accusé de réception de GAME_INIT

    // --- Jeu en temps réel ---
    PLAYER_MOVE,      // client → serveur : déplacement
    BOMB_PLACE,       // client → serveur : poser une bombe
    GAME_STATE,       // serveur → clients : snapshot de l'état du jeu
    BOMB_EXPLODE,     // serveur → clients : explosion d'une bombe
    PLAYER_DEATH,     // serveur → clients : mort d'un joueur
    GAME_OVER,        // serveur → clients : fin de partie

    // --- Divers ---
    ERROR             // serveur → client : message d'erreur
}
