package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Serveur → salon : compte à rebours avant le lancement de la partie. */
public record LobbyCountdownMessage(int secondsRemaining) implements Message {
    @Override public MessageType getType() { return MessageType.LOBBY_COUNTDOWN; }
}
