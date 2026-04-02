package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.EnumMap;
import java.util.Map;

/**
 * Singleton dispatcher that routes each incoming {@link Message} to its registered
 * {@link MessageCommand} implementation (Command pattern).
 * <p>
 * Using an {@link EnumMap} gives O(1) dispatch by message type without any
 * {@code if/else} or {@code switch} logic in the I/O loop.
 * All {@link MessageCommand} instances are stateless and shared across threads,
 * so no synchronisation is needed here.
 */
public class MessageRouter {

    private static final MessageRouter INSTANCE = new MessageRouter();

    /** Maps each supported message type to its handler. Built once at construction. */
    private final Map<MessageType, MessageCommand> commands = new EnumMap<>(MessageType.class);

    private MessageRouter() {
        commands.put(MessageType.CONNECT,              new ConnectCommand());
        commands.put(MessageType.JOIN_LOBBY,           new JoinLobbyCommand());
        commands.put(MessageType.LEAVE_LOBBY,          new LeaveLobbyCommand());
        commands.put(MessageType.PLAYER_READY,         new PlayerReadyCommand());
        commands.put(MessageType.CHAT_MESSAGE,         new ChatCommand());
        commands.put(MessageType.PLAYER_MOVE,          new PlayerMoveCommand());
        commands.put(MessageType.BOMB_PLACE,           new BombPlaceCommand());
        commands.put(MessageType.GAME_INIT_ACK,        new GameInitAckCommand());
        commands.put(MessageType.REQUEST_LOBBY_STATE,  new RequestLobbyStateCommand());
    }

    /** @return the singleton instance */
    public static MessageRouter getInstance() { return INSTANCE; }

    /**
     * Looks up and invokes the command registered for {@code message.getType()}.
     * Logs an error if no command is registered for the given type
     * (indicates a client/server protocol mismatch).
     *
     * @param message the incoming message
     * @param sender  the client that sent it
     */
    public void route(Message message, ClientHandler sender) {
        MessageCommand cmd = commands.get(message.getType());
        if (cmd != null) {
            cmd.execute(message, sender);
        } else {
            Logger.getInstance().error("Aucune commande pour le type : " + message.getType());
        }
    }
}
