package fr.sae2026.s4.ajqmgabb.common.network;

public enum MessageType {
    CONNECT,
    LOBBY_LIST,
    JOIN_LOBBY,
    LEAVE_LOBBY,
    LOBBY_UPDATE,
    PLAYER_READY,
    CHAT_MESSAGE,
    GAME_INIT,
    GAME_INIT_ACK,
    PLAYER_MOVE,
    BOMB_PLACE,
    BOMB_EXPLODE,
    PLAYER_DEATH,
    GAME_STATE,
    GAME_OVER,
    COUNTDOWN,
    REQUEST_LOBBY_STATE,
    NUCLEAR_EXPLODE
}
