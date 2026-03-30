package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.dto.LobbyInfoDTO;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

import java.util.List;

/** Serveur → Client : liste de tous les salons disponibles. */
public record LobbyListMessage(List<LobbyInfoDTO> lobbies) implements Message {
    @Override public MessageType getType() { return MessageType.LOBBY_LIST; }
}
