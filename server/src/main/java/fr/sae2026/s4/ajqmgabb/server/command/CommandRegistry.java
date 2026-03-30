package fr.sae2026.s4.ajqmgabb.server.command;

import fr.sae2026.s4.ajqmgabb.common.network.MessageType;
import fr.sae2026.s4.ajqmgabb.server.command.commands.BombPlaceCommand;
import fr.sae2026.s4.ajqmgabb.server.command.commands.ChatCommand;
import fr.sae2026.s4.ajqmgabb.server.command.commands.GameInitAckCommand;
import fr.sae2026.s4.ajqmgabb.server.command.commands.JoinLobbyCommand;
import fr.sae2026.s4.ajqmgabb.server.command.commands.LeaveLobbyCommand;
import fr.sae2026.s4.ajqmgabb.server.command.commands.PlayerMoveCommand;
import fr.sae2026.s4.ajqmgabb.server.command.commands.PlayerReadyCommand;

import java.util.EnumMap;
import java.util.Map;

/**
 * Registre central des commandes de traitement de messages.
 *
 * <p>Pattern : <b>Commande</b> — associe chaque {@link MessageType} à son handler.</p>
 */
public class CommandRegistry {

    private static final Map<MessageType, MessageCommand> COMMANDS = new EnumMap<>(MessageType.class);

    static {
        COMMANDS.put(MessageType.JOIN_LOBBY,     new JoinLobbyCommand());
        COMMANDS.put(MessageType.LEAVE_LOBBY,    new LeaveLobbyCommand());
        COMMANDS.put(MessageType.PLAYER_READY,   new PlayerReadyCommand());
        COMMANDS.put(MessageType.CHAT,           new ChatCommand());
        COMMANDS.put(MessageType.GAME_INIT_ACK,  new GameInitAckCommand());
        COMMANDS.put(MessageType.PLAYER_MOVE,    new PlayerMoveCommand());
        COMMANDS.put(MessageType.BOMB_PLACE,     new BombPlaceCommand());
        // Ajouter ici les nouvelles commandes
    }

    private CommandRegistry() {}

    /**
     * Retourne la commande associée au type de message.
     * Si aucune commande n'est enregistrée, retourne une commande vide (pas d'erreur).
     */
    public static MessageCommand get(MessageType type) {
        return COMMANDS.getOrDefault(type, (msg, handler, server) ->
                fr.sae2026.s4.ajqmgabb.common.logger.Logger.getInstance()
                        .warning("Aucune commande pour le type : " + type));
    }
}
