package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.dto.GameInitDTO;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Serveur → client : données complètes pour initialiser la partie (carte, joueurs, etc.). */
public record GameInitMessage(GameInitDTO data) implements Message {
    @Override public MessageType getType() { return MessageType.GAME_INIT; }
}
