package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Envoyé par le client au serveur lors de la connexion initiale. */
public class ConnectMessage extends Message {

    private final String pseudo;

    public ConnectMessage(String pseudo) {
        this.pseudo = pseudo;
    }

    public String getPseudo() { return pseudo; }

    @Override
    public MessageType getType() { return MessageType.CONNECT; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(pseudo);
    }

    static ConnectMessage read(DataInputStream in) throws IOException {
        return new ConnectMessage(in.readUTF());
    }
}
