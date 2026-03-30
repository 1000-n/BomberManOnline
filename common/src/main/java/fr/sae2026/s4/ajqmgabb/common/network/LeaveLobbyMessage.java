package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Client → serveur : le joueur quitte son salon actuel. */
public class LeaveLobbyMessage extends Message {

    @Override
    public MessageType getType() { return MessageType.LEAVE_LOBBY; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {}

    static LeaveLobbyMessage read(DataInputStream in) throws IOException {
        return new LeaveLobbyMessage();
    }
}
