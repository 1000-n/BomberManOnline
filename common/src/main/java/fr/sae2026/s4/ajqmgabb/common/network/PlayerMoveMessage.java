package fr.sae2026.s4.ajqmgabb.common.network;

import fr.sae2026.s4.ajqmgabb.common.model.entity.Direction;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Client → serveur : déplacement du joueur dans une direction. */
public class PlayerMoveMessage extends Message {

    private final Direction direction;

    public PlayerMoveMessage(Direction direction) {
        this.direction = direction;
    }

    public Direction getDirection() { return direction; }

    @Override
    public MessageType getType() { return MessageType.PLAYER_MOVE; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeByte(direction.ordinal());
    }

    static PlayerMoveMessage read(DataInputStream in) throws IOException {
        return new PlayerMoveMessage(Direction.values()[in.readUnsignedByte()]);
    }
}