package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Server → Client: pushes the current state of a lobby to all its members.
 *
 * <p>This message is broadcast to every player in a lobby whenever its membership or ready
 * state changes — for example when a player joins, leaves, or toggles their ready flag.
 * The client uses it to refresh the waiting-room UI (player list, ready checkmarks, slot count).</p>
 *
 * <p>The {@code playerPseudos} and {@code readyFlags} arrays are guaranteed to have the same
 * length; entry {@code i} of one corresponds to entry {@code i} of the other.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   UTF  lobbyId       — identifier of the lobby being described
 *   int  maxPlayers    — maximum capacity of the lobby
 *   int  count         — number of players currently in the lobby
 *   [per player, in the order they joined]
 *     UTF     pseudo   — display name
 *     boolean ready    — whether this player has toggled the ready flag
 * </pre>
 * </p>
 *
 * @see JoinLobbyMessage
 * @see PlayerReadyMessage
 * @see MessageType#LOBBY_UPDATE
 */
public class LobbyUpdateMessage extends Message {

    private final String    lobbyId;
    private final String[]  playerPseudos;
    private final boolean[] readyFlags;
    private final int       maxPlayers;

    /**
     * Constructs a {@code LobbyUpdateMessage}.
     *
     * @param lobbyId       the unique identifier of the lobby
     * @param playerPseudos display names of all players currently in the lobby; must not be {@code null}
     * @param readyFlags    ready state of each player, in the same order as {@code playerPseudos};
     *                      must have the same length as {@code playerPseudos}
     * @param maxPlayers    maximum number of players the lobby can accommodate
     */
    public LobbyUpdateMessage(String lobbyId, String[] playerPseudos,
                              boolean[] readyFlags, int maxPlayers) {
        this.lobbyId       = lobbyId;
        this.playerPseudos = playerPseudos;
        this.readyFlags    = readyFlags;
        this.maxPlayers    = maxPlayers;
    }

    /**
     * Returns the unique identifier of the lobby this update refers to.
     *
     * @return the lobby ID; never {@code null}
     */
    public String    getLobbyId()        { return lobbyId; }

    /**
     * Returns the display names of all players currently in the lobby.
     * Index {@code i} corresponds to {@link #getReadyFlags()}{@code [i]}.
     *
     * @return player pseudo array; never {@code null}
     */
    public String[]  getPlayerPseudos()  { return playerPseudos; }

    /**
     * Returns the ready flags of all players in the lobby.
     * Index {@code i} corresponds to {@link #getPlayerPseudos()}{@code [i]}.
     *
     * @return boolean array of ready states; never {@code null}
     */
    public boolean[] getReadyFlags()     { return readyFlags; }

    /**
     * Returns the maximum number of players that can join this lobby.
     *
     * @return the lobby capacity
     */
    public int       getMaxPlayers()     { return maxPlayers; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.LOBBY_UPDATE; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes: {@code lobbyId} (UTF), {@code maxPlayers} (int), {@code playerPseudos.length} (int),
     * then for each player: {@code pseudo} (UTF) followed immediately by {@code ready} (boolean).</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(lobbyId);
        out.writeInt(maxPlayers);
        out.writeInt(playerPseudos.length);
        for (int i = 0; i < playerPseudos.length; i++) {
            out.writeUTF(playerPseudos[i]);
            out.writeBoolean(readyFlags[i]);
        }
    }

    /**
     * Reads a {@code LobbyUpdateMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static LobbyUpdateMessage read(DataInputStream in) throws IOException {
        String  id    = in.readUTF();
        int     max   = in.readInt();
        int     count = in.readInt();
        String[]  pseudos = new String[count];
        boolean[] ready   = new boolean[count];
        for (int i = 0; i < count; i++) {
            pseudos[i] = in.readUTF();
            ready[i]   = in.readBoolean();
        }
        return new LobbyUpdateMessage(id, pseudos, ready, max);
    }
}
