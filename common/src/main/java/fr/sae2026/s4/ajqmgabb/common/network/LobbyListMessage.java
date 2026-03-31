package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Serveur → client : liste des salons disponibles. */
public class LobbyListMessage extends Message {

    public record LobbyEntry(String id, String name, int playerCount, int maxPlayers) {}

    private final List<LobbyEntry> lobbies;

    public LobbyListMessage(List<LobbyEntry> lobbies) {
        this.lobbies = lobbies;
    }

    public List<LobbyEntry> getLobbies() { return lobbies; }

    @Override
    public MessageType getType() { return MessageType.LOBBY_LIST; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(lobbies.size());
        for (LobbyEntry e : lobbies) {
            out.writeUTF(e.id());
            out.writeUTF(e.name());
            out.writeInt(e.playerCount());
            out.writeInt(e.maxPlayers());
        }
    }

    static LobbyListMessage read(DataInputStream in) throws IOException {
        int count = in.readInt();
        List<LobbyEntry> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(new LobbyEntry(in.readUTF(), in.readUTF(), in.readInt(), in.readInt()));
        }
        return new LobbyListMessage(list);
    }
}
