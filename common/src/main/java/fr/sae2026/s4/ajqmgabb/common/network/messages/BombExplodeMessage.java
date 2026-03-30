package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

import java.util.List;

/** Serveur → clients : une bombe a explosé, cases affectées. */
public record BombExplodeMessage(int bombId, int originX, int originY, List<int[]> affectedCells) implements Message {
    @Override public MessageType getType() { return MessageType.BOMB_EXPLODE; }
}
