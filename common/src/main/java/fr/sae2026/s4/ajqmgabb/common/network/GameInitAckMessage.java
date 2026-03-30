package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Client → serveur : accusé de réception de GAME_INIT. */
public class GameInitAckMessage extends Message {

    @Override
    public MessageType getType() { return MessageType.GAME_INIT_ACK; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {}

    static GameInitAckMessage read(DataInputStream in) throws IOException {
        return new GameInitAckMessage();
    }
}