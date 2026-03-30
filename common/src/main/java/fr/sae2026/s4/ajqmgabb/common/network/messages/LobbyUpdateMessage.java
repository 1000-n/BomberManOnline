package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.dto.LobbyInfoDTO;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Serveur → tous : mise à jour de l'état d'un salon (nb joueurs, état). */
public record LobbyUpdateMessage(LobbyInfoDTO lobby) implements Message {
    @Override public MessageType getType() { return MessageType.LOBBY_UPDATE; }
}
