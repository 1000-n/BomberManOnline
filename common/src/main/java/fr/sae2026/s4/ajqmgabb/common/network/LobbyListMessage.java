package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Server → Client: delivers the list of all currently open lobbies that a player can join.
 *
 * <p>This message is sent in response to a client connecting to the server or navigating to
 * the lobby browser screen.  Each entry in the list gives just enough information for the
 * client to display a lobby row (ID, name, occupancy) without exposing full lobby details.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   int  count            — number of lobby entries
 *   [per entry]
 *     UTF  id             — unique lobby identifier
 *     UTF  name           — human-readable lobby name
 *     int  playerCount    — current number of connected players
 *     int  maxPlayers     — maximum capacity of the lobby
 * </pre>
 * </p>
 *
 * @see JoinLobbyMessage
 * @see MessageType#LOBBY_LIST
 */
public class LobbyListMessage extends Message {

    /**
     * Lightweight summary of a single lobby, suitable for display in the lobby browser.
     *
     * @param id          unique server-assigned lobby identifier
     * @param name        human-readable lobby name chosen at creation time
     * @param playerCount number of players currently in the lobby
     * @param maxPlayers  maximum number of players the lobby can hold
     */
    public record LobbyEntry(String id, String name, int playerCount, int maxPlayers) {}

    private final List<LobbyEntry> lobbies;

    /**
     * Constructs a {@code LobbyListMessage}.
     *
     * @param lobbies the list of available lobbies; must not be {@code null}, but may be empty
     */
    public LobbyListMessage(List<LobbyEntry> lobbies) {
        this.lobbies = lobbies;
    }

    /**
     * Returns the list of available lobbies.
     *
     * @return an unmodifiable (or live) list of lobby entries; never {@code null}
     */
    public List<LobbyEntry> getLobbies() { return lobbies; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.LOBBY_LIST; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes the entry count (int), then for each {@link LobbyEntry}:
     * {@code id} (UTF), {@code name} (UTF), {@code playerCount} (int), {@code maxPlayers} (int).</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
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

    /**
     * Reads a {@code LobbyListMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static LobbyListMessage read(DataInputStream in) throws IOException {
        int count = in.readInt();
        List<LobbyEntry> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(new LobbyEntry(in.readUTF(), in.readUTF(), in.readInt(), in.readInt()));
        }
        return new LobbyListMessage(list);
    }
}
