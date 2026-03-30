package fr.sae2026.s4.ajqmgabb.common.network.messages;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.network.MessageType;

/**
 * Client → Serveur : intention de déplacement du joueur.
 * Le serveur valide et applique le mouvement côté logique de jeu.
 */
public record PlayerMoveMessage(int playerId, Direction direction) implements Message {
    @Override public MessageType getType() { return MessageType.PLAYER_MOVE; }

    public enum Direction { UP, DOWN, LEFT, RIGHT }
}
