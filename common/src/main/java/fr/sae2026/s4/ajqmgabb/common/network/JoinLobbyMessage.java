package fr.sae2026.s4.ajqmgabb.common.network;

import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Client → serveur : rejoindre ou créer un salon. lobbyId vide = créer. */
public class JoinLobbyMessage extends Message {

    private final String              lobbyId;    // vide = créer un nouveau salon
    private final String              lobbyName;  // utilisé seulement lors de la création
    private final int                 aiCount;    // nb d'IA à ajouter (0 = partie réseau pure)
    private final int                 width;
    private final int                 height;
    private final GenerationAlgorithm algorithm;

    public JoinLobbyMessage(String lobbyId, String lobbyName) {
        this(lobbyId, lobbyName, 0);
    }

    public JoinLobbyMessage(String lobbyId, String lobbyName, int aiCount) {
        this(lobbyId, lobbyName, aiCount, 15, 15);
    }

    public JoinLobbyMessage(String lobbyId, String lobbyName, int aiCount, int width, int height) {
        this(lobbyId, lobbyName, aiCount, width, height, GenerationAlgorithm.DFS);
    }

    public JoinLobbyMessage(String lobbyId, String lobbyName, int aiCount, int width, int height,
                            GenerationAlgorithm algorithm) {
        this.lobbyId   = lobbyId   != null ? lobbyId   : "";
        this.lobbyName = lobbyName != null ? lobbyName : "";
        this.aiCount   = Math.max(0, aiCount);
        this.width     = width;
        this.height    = height;
        this.algorithm = algorithm != null ? algorithm : GenerationAlgorithm.DFS;
    }

    public String              getLobbyId()   { return lobbyId; }
    public String              getLobbyName() { return lobbyName; }
    public int                 getAiCount()   { return aiCount; }
    public boolean             isCreateNew()  { return lobbyId.isEmpty(); }
    public int                 getWidth()     { return width; }
    public int                 getHeight()    { return height; }
    public GenerationAlgorithm getAlgorithm() { return algorithm; }

    @Override
    public MessageType getType() { return MessageType.JOIN_LOBBY; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(lobbyId);
        out.writeUTF(lobbyName);
        out.writeInt(aiCount);
        out.writeInt(width);
        out.writeInt(height);
        out.writeByte(algorithm.ordinal());
    }

    static JoinLobbyMessage read(DataInputStream in) throws IOException {
        String lobbyId   = in.readUTF();
        String lobbyName = in.readUTF();
        int    aiCount   = in.readInt();
        int    width     = in.readInt();
        int    height    = in.readInt();
        int    algoOrd   = in.readUnsignedByte();
        GenerationAlgorithm algo = algoOrd < GenerationAlgorithm.values().length
                ? GenerationAlgorithm.values()[algoOrd]
                : GenerationAlgorithm.DFS;
        return new JoinLobbyMessage(lobbyId, lobbyName, aiCount, width, height, algo);
    }
}