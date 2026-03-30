package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Client → serveur : rejoindre ou créer un salon. lobbyId vide = créer. */
public class JoinLobbyMessage extends Message {

    private final String lobbyId;   // vide = créer un nouveau salon
    private final String lobbyName; // utilisé seulement lors de la création

    public JoinLobbyMessage(String lobbyId, String lobbyName) {
        this.lobbyId   = lobbyId   != null ? lobbyId   : "";
        this.lobbyName = lobbyName != null ? lobbyName : "";
    }

    public String getLobbyId()   { return lobbyId; }
    public String getLobbyName() { return lobbyName; }
    public boolean isCreateNew() { return lobbyId.isEmpty(); }

    @Override
    public MessageType getType() { return MessageType.JOIN_LOBBY; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(lobbyId);
        out.writeUTF(lobbyName);
    }

    static JoinLobbyMessage read(DataInputStream in) throws IOException {
        return new JoinLobbyMessage(in.readUTF(), in.readUTF());
    }
}