package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Client → serveur : le joueur indique qu'il est prêt. */
public class PlayerReadyMessage extends Message {

    @Override
    public MessageType getType() { return MessageType.PLAYER_READY; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {}

    static PlayerReadyMessage read(DataInputStream in) throws IOException {
        return new PlayerReadyMessage();
    }
}