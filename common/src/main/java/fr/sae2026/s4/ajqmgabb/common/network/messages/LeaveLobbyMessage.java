package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Client → Serveur : quitter le salon actuel. */
public record LeaveLobbyMessage(int playerId) implements Message {
    @Override public MessageType getType() { return MessageType.LEAVE_LOBBY; }
}
