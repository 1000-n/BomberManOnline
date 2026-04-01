package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Classe de base pour tous les messages du protocole réseau.
 * Format binaire : 1 octet type (ordinal de MessageType), puis les données.
 */
public abstract class Message {

    public abstract MessageType getType();

    protected abstract void writeData(DataOutputStream out) throws IOException;

    /**
     * Sérialise le message (type + données) et flush le stream.
     */
    public final void send(DataOutputStream out) throws IOException {
        out.writeByte(getType().ordinal());
        writeData(out);
        out.flush();
    }

    /**
     * Désérialise un message depuis le stream. Bloquant jusqu'à réception.
     * Dispatch vers la classe concrète selon le type (pattern Fabrique).
     */
    public static Message readFrom(DataInputStream in) throws IOException {
        int typeId = in.readUnsignedByte();
        MessageType[] types = MessageType.values();
        if (typeId >= types.length) {
            throw new IOException("Type de message inconnu : " + typeId + " (connexion non-Bomberman ?)");
        }
        MessageType type = types[typeId];
        return switch (type) {
            case CONNECT       -> ConnectMessage.read(in);
            case LOBBY_LIST    -> LobbyListMessage.read(in);
            case JOIN_LOBBY    -> JoinLobbyMessage.read(in);
            case LEAVE_LOBBY   -> LeaveLobbyMessage.read(in);
            case LOBBY_UPDATE  -> LobbyUpdateMessage.read(in);
            case PLAYER_READY  -> PlayerReadyMessage.read(in);
            case CHAT_MESSAGE  -> ChatMessage.read(in);
            case GAME_INIT     -> GameInitMessage.read(in);
            case GAME_INIT_ACK -> GameInitAckMessage.read(in);
            case PLAYER_MOVE   -> PlayerMoveMessage.read(in);
            case BOMB_PLACE    -> BombPlaceMessage.read(in);
            case BOMB_EXPLODE  -> BombExplodeMessage.read(in);
            case PLAYER_DEATH  -> PlayerDeathMessage.read(in);
            case GAME_STATE    -> GameStateMessage.read(in);
            case GAME_OVER     -> GameOverMessage.read(in);
            case COUNTDOWN            -> CountdownMessage.read(in);
            case REQUEST_LOBBY_STATE  -> RequestLobbyStateMessage.read(in);
            case NUCLEAR_EXPLODE      -> NuclearExplodeMessage.read(in);
        };
    }
}
