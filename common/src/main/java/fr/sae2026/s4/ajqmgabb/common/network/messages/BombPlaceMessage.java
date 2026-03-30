package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/** Client → Serveur : demande de poser une bombe à la position actuelle. */
public record BombPlaceMessage(int playerId) implements Message {
    @Override public MessageType getType() { return MessageType.BOMB_PLACE; }
}
