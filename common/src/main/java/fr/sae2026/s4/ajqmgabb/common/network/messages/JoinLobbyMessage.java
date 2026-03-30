package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Client → Serveur : demande de rejoindre un salon. */
public record JoinLobbyMessage(int lobbyId, String pseudo) implements Message {
    @Override public MessageType getType() { return MessageType.JOIN_LOBBY; }
}
