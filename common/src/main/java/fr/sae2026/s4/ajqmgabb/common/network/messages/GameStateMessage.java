package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.dto.GameStateDTO;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Serveur → clients : snapshot de l'état du jeu, envoyé à chaque itération. */
public record GameStateMessage(GameStateDTO state) implements Message {
    @Override public MessageType getType() { return MessageType.GAME_STATE; }
}
