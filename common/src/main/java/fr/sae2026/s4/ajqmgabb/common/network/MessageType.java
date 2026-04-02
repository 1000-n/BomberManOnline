package fr.sae2026.s4.ajqmgabb.common.network;

/**
 * Exhaustive enumeration of every message type exchanged between clients and the server.
 *
 * <p>The ordinal of each constant (i.e. its position in declaration order, starting at 0)
 * is serialised as a single unsigned byte at the very beginning of every TCP message.
 * {@link Message#readFrom(DataInputStream)} reads this byte and uses it as an index into
 * {@link #values()} to dispatch to the correct concrete subclass.</p>
 *
 * <p><strong>Important:</strong> the declaration order of these constants must never be
 * changed, as doing so would alter the ordinals and break binary compatibility with any
 * already-deployed client or server.  New message types must always be appended at the end.</p>
 *
 * <p>Each constant is annotated with its communication direction:
 * <ul>
 *   <li><em>Client → Server</em>: sent by the client, processed by the server.</li>
 *   <li><em>Server → Client</em>: sent by the server, processed by the client.</li>
 *   <li><em>Bidirectional</em>: may be sent in either direction.</li>
 * </ul>
 * </p>
 *
 * @see Message
 * @see Message#readFrom(java.io.DataInputStream)
 */
public enum MessageType {
    CONNECT,             // Client → Server : initial connection with player pseudo
    LOBBY_LIST,          // Server → Client : list of available lobbies
    JOIN_LOBBY,          // Client → Server : join or create a lobby
    LEAVE_LOBBY,         // Client → Server : leave current lobby
    LOBBY_UPDATE,        // Server → Client : current lobby state (players + ready flags)
    PLAYER_READY,        // Client → Server : player signals ready
    CHAT_MESSAGE,        // Bidirectional   : chat message in lobby or in game
    GAME_INIT,           // Server → Client : full game initialisation payload
    GAME_INIT_ACK,       // Client → Server : acknowledgement of GAME_INIT receipt
    PLAYER_MOVE,         // Client → Server : movement direction input
    BOMB_PLACE,          // Client → Server : request to place a bomb at current position
    BOMB_EXPLODE,        // Server → Client : bomb detonation with affected cells
    PLAYER_DEATH,        // Server → Client : a player has died
    GAME_STATE,          // Server → Client : full game snapshot broadcast (~60 FPS)
    GAME_OVER,           // Server → Client : game ended, with winner info
    COUNTDOWN,           // Server → Client : seconds remaining before game start
    REQUEST_LOBBY_STATE, // Client → Server : request current lobby state (e.g. on reconnect)
    NUCLEAR_EXPLODE      // Server → Client : nuclear bomb detonation with affected cells
}
