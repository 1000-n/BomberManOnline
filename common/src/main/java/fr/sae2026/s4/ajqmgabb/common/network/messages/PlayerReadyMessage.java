package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Client → Serveur : le joueur indique son état de préparation. */
public record PlayerReadyMessage(int playerId, boolean ready) implements Message {
    @Override public MessageType getType() { return MessageType.PLAYER_READY; }
}
