package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Serveur → clients : un joueur est mort. */
public record PlayerDeathMessage(int playerId) implements Message {
    @Override public MessageType getType() { return MessageType.PLAYER_DEATH; }
}
