package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.EnumMap;
import java.util.Map;

/**
 * Pattern Commande — registre des commandes serveur.
 * Chaque MessageType entrant est dispatché vers son implémentation de MessageCommand.
 */
public class MessageRouter {

    private static final MessageRouter INSTANCE = new MessageRouter();

    private final Map<MessageType, MessageCommand> commands = new EnumMap<>(MessageType.class);

    private MessageRouter() {
        commands.put(MessageType.CONNECT,       new ConnectCommand());
        commands.put(MessageType.JOIN_LOBBY,    new JoinLobbyCommand());
        commands.put(MessageType.LEAVE_LOBBY,   new LeaveLobbyCommand());
        commands.put(MessageType.PLAYER_READY,  new PlayerReadyCommand());
        commands.put(MessageType.CHAT_MESSAGE,  new ChatCommand());
        commands.put(MessageType.PLAYER_MOVE,   new PlayerMoveCommand());
        commands.put(MessageType.BOMB_PLACE,    new BombPlaceCommand());
        commands.put(MessageType.GAME_INIT_ACK,        new GameInitAckCommand());
        commands.put(MessageType.REQUEST_LOBBY_STATE,  new RequestLobbyStateCommand());
    }

    public static MessageRouter getInstance() { return INSTANCE; }

    public void route(Message message, ClientHandler sender) {
        MessageCommand cmd = commands.get(message.getType());
        if (cmd != null) {
            cmd.execute(message, sender);
        } else {
            Logger.getInstance().error("Aucune commande pour le type : " + message.getType());
        }
    }
}
