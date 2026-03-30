package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Serveur → clients : fin de partie. {@code winnerId} est -1 en cas d'égalité. */
public record GameOverMessage(int winnerId, String winnerPseudo) implements Message {
    @Override public MessageType getType() { return MessageType.GAME_OVER; }
}
