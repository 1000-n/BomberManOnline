package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Serveur → client : un joueur est mort. */
public class PlayerDeathMessage extends Message {

    private final int playerId;

    public PlayerDeathMessage(int playerId) {
        this.playerId = playerId;
    }

    public int getPlayerId() { return playerId; }

    @Override
    public MessageType getType() { return MessageType.PLAYER_DEATH; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(playerId);
    }

    static PlayerDeathMessage read(DataInputStream in) throws IOException {
        return new PlayerDeathMessage(in.readInt());
    }
}
