package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Client ↔ Serveur : message de chat (salon ou partie). */
public record ChatMessage(int senderId, String pseudo, String content, long timestamp) implements Message {
    @Override public MessageType getType() { return MessageType.CHAT; }
}
