package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Server → Client: full game initialisation payload sent exactly once before the game loop starts.
 *
 * <p>This is the largest message in the protocol.  It gives the client everything it needs to
 * render the initial game state: which player ID was assigned to it, the complete maze grid, and
 * the spawn data for every player (including AI-controlled ones).</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   int    localPlayerId   — server-assigned ID of the receiving client's own player
 *   int    mazeWidth       — number of columns in the maze
 *   int    mazeHeight      — number of rows in the maze
 *   byte[] cells           — mazeWidth × mazeHeight bytes, row-major order (index = y * mazeWidth + x);
 *                            each byte is the ordinal of the corresponding CellType constant
 *   int    playerCount     — number of players (human + AI) in the game
 *   [per player]
 *     int  id              — server-assigned player ID
 *     UTF  pseudo          — display name
 *     int  x               — initial grid column
 *     int  y               — initial grid row
 *     int  hp              — initial hit points
 * </pre>
 * </p>
 *
 * <p>The client must reply with a {@link GameInitAckMessage} to signal that it has processed
 * this message.  The server waits for ACKs from all clients before starting the game loop.</p>
 *
 * @see GameInitAckMessage
 * @see MessageType#GAME_INIT
 */
public class GameInitMessage extends Message {

    /**
     * Immutable snapshot of a player's initial state at game start.
     *
     * @param id     server-assigned unique identifier for this player
     * @param pseudo the player's display name
     * @param x      initial grid column (0-indexed)
     * @param y      initial grid row (0-indexed)
     * @param hp     starting hit points
     */
    public record PlayerInfo(int id, String pseudo, int x, int y, int hp) {}

    private final int         localPlayerId;
    private final PlayerInfo[] players;
    private final int         mazeWidth;
    private final int         mazeHeight;
    private final byte[]      cells;

    /**
     * Constructs a {@code GameInitMessage}.
     *
     * @param localPlayerId the ID the server assigned to the receiving client
     * @param players       array of all players in the game (human + AI); must not be {@code null}
     * @param mazeWidth     number of columns in the maze
     * @param mazeHeight    number of rows in the maze
     * @param cells         row-major array of {@code CellType} ordinals; length must equal
     *                      {@code mazeWidth * mazeHeight}
     */
    public GameInitMessage(int localPlayerId, PlayerInfo[] players,
                           int mazeWidth, int mazeHeight, byte[] cells) {
        this.localPlayerId = localPlayerId;
        this.players       = players;
        this.mazeWidth     = mazeWidth;
        this.mazeHeight    = mazeHeight;
        this.cells         = cells;
    }

    /**
     * Returns the server-assigned ID of the player controlled by the receiving client.
     * The client uses this to distinguish its own player from the others in the {@link GameStateMessage}.
     *
     * @return the local player ID
     */
    public int          getLocalPlayerId() { return localPlayerId; }

    /**
     * Returns the initial state of every player in the game, including AI players.
     *
     * @return player info array; never {@code null}
     */
    public PlayerInfo[] getPlayers()       { return players; }

    /**
     * Returns the number of columns in the maze grid.
     *
     * @return maze width in cells
     */
    public int          getMazeWidth()     { return mazeWidth; }

    /**
     * Returns the number of rows in the maze grid.
     *
     * @return maze height in cells
     */
    public int          getMazeHeight()    { return mazeHeight; }

    /**
     * Returns the maze cell data as a flat byte array in row-major order.
     * The {@code CellType} of the cell at column {@code x}, row {@code y} is
     * {@code CellType.values()[cells[y * mazeWidth + x]]}.
     *
     * @return the cell array; length equals {@code mazeWidth * mazeHeight}
     */
    public byte[]       getCells()         { return cells; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.GAME_INIT; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes: {@code localPlayerId}, {@code mazeWidth}, {@code mazeHeight} (ints),
     * the raw {@code cells} bytes, {@code players.length} (int), then for each player:
     * {@code id}, {@code pseudo} (UTF), {@code x}, {@code y}, {@code hp} (ints).</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(localPlayerId);
        out.writeInt(mazeWidth);
        out.writeInt(mazeHeight);
        out.write(cells);
        out.writeInt(players.length);
        for (PlayerInfo p : players) {
            out.writeInt(p.id());
            out.writeUTF(p.pseudo());
            out.writeInt(p.x());
            out.writeInt(p.y());
            out.writeInt(p.hp());
        }
    }

    /**
     * Reads a {@code GameInitMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static GameInitMessage read(DataInputStream in) throws IOException {
        int    localId = in.readInt();
        int    w       = in.readInt();
        int    h       = in.readInt();
        byte[] cells   = new byte[w * h]; // row-major: index = y * w + x
        in.readFully(cells);              // read all cell bytes in one call
        int    pCount  = in.readInt();
        PlayerInfo[] players = new PlayerInfo[pCount];
        for (int i = 0; i < pCount; i++) {
            players[i] = new PlayerInfo(
                in.readInt(), in.readUTF(), in.readInt(), in.readInt(), in.readInt()
            );
        }
        return new GameInitMessage(localId, players, w, h, cells);
    }
}
