package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Client → Serveur : accusé de réception du message GAME_INIT. */
public record GameInitAckMessage(int playerId) implements Message {
    @Override public MessageType getType() { return MessageType.GAME_INIT_ACK; }
}
