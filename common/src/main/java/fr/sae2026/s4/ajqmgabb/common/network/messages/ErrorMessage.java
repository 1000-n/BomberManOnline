package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Serveur → client : message d'erreur (salon plein, partie déjà commencée, etc.). */
public record ErrorMessage(String code, String description) implements Message {
    @Override public MessageType getType() { return MessageType.ERROR; }

    public static final String LOBBY_FULL = "LOBBY_FULL";
    public static final String LOBBY_STARTED = "LOBBY_STARTED";
    public static final String INVALID_MOVE = "INVALID_MOVE";
}
