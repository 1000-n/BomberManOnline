package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Client → serveur : rejoindre ou créer un salon. lobbyId vide = créer. */
public class JoinLobbyMessage extends Message {

    private final String lobbyId;   // vide = créer un nouveau salon
    private final String lobbyName; // utilisé seulement lors de la création
    private final int    aiCount;   // nb d'IA à ajouter (0 = partie réseau pure)

    public JoinLobbyMessage(String lobbyId, String lobbyName) {
        this(lobbyId, lobbyName, 0);
    }

    public JoinLobbyMessage(String lobbyId, String lobbyName, int aiCount) {
        this.lobbyId   = lobbyId   != null ? lobbyId   : "";
        this.lobbyName = lobbyName != null ? lobbyName : "";
        this.aiCount   = Math.max(0, aiCount);
    }

    public String  getLobbyId()   { return lobbyId; }
    public String  getLobbyName() { return lobbyName; }
    public int     getAiCount()   { return aiCount; }
    public boolean isCreateNew()  { return lobbyId.isEmpty(); }

    @Override
    public MessageType getType() { return MessageType.JOIN_LOBBY; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(lobbyId);
        out.writeUTF(lobbyName);
        out.writeInt(aiCount);
    }

    static JoinLobbyMessage read(DataInputStream in) throws IOException {
        String lobbyId   = in.readUTF();
        String lobbyName = in.readUTF();
        int    aiCount   = in.readInt();
        return new JoinLobbyMessage(lobbyId, lobbyName, aiCount);
    }
}