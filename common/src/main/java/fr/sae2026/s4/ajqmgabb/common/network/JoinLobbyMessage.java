package fr.sae2026.s4.ajqmgabb.common.network;

import fr.sae2026.s4.ajqmgabb.common.model.maze.factory.GenerationAlgorithm;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Client → Server: request to join an existing lobby or to create a brand-new one.
 *
 * <p>If {@code lobbyId} is empty, the server interprets this as a creation request and uses
 * the remaining fields ({@code lobbyName}, {@code aiCount}, {@code width}, {@code height},
 * {@code algorithm}) to configure the new lobby.  If {@code lobbyId} is non-empty, the server
 * looks up the corresponding lobby and adds the player to it, ignoring the creation-only fields.</p>
 *
 * <p>Multiple constructors are provided for convenience; all delegate to the fully-qualified
 * constructor with sensible defaults (15×15 grid, no AI, DFS generation).</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   UTF   lobbyId    — target lobby ID, or empty string to create a new lobby
 *   UTF   lobbyName  — desired lobby name (used only on creation)
 *   int   aiCount    — number of AI players to inject (0 = network-only)
 *   int   width      — maze width in cells
 *   int   height     — maze height in cells
 *   byte  algorithm  — GenerationAlgorithm ordinal (unsigned)
 * </pre>
 * </p>
 *
 * @see LeaveLobbyMessage
 * @see MessageType#JOIN_LOBBY
 */
public class JoinLobbyMessage extends Message {

    private final String              lobbyId;    // empty string = create a new lobby
    private final String              lobbyName;  // used only on lobby creation
    private final int                 aiCount;    // number of AI players to add (0 = network-only game)
    private final int                 width;
    private final int                 height;
    private final GenerationAlgorithm algorithm;

    /**
     * Convenience constructor for joining an existing lobby or creating one with no AI and a 15×15 grid.
     *
     * @param lobbyId   existing lobby ID to join, or empty string to create a new lobby
     * @param lobbyName desired name for the new lobby (ignored when joining)
     */
    public JoinLobbyMessage(String lobbyId, String lobbyName) {
        this(lobbyId, lobbyName, 0);
    }

    /**
     * Convenience constructor with a default 15×15 grid and DFS generation algorithm.
     *
     * @param lobbyId   existing lobby ID to join, or empty string to create a new lobby
     * @param lobbyName desired name for the new lobby (ignored when joining)
     * @param aiCount   number of AI players to add; clamped to zero if negative
     */
    public JoinLobbyMessage(String lobbyId, String lobbyName, int aiCount) {
        this(lobbyId, lobbyName, aiCount, 15, 15);
    }

    /**
     * Convenience constructor with the default DFS generation algorithm.
     *
     * @param lobbyId   existing lobby ID to join, or empty string to create a new lobby
     * @param lobbyName desired name for the new lobby (ignored when joining)
     * @param aiCount   number of AI players to add; clamped to zero if negative
     * @param width     maze width in cells
     * @param height    maze height in cells
     */
    public JoinLobbyMessage(String lobbyId, String lobbyName, int aiCount, int width, int height) {
        this(lobbyId, lobbyName, aiCount, width, height, GenerationAlgorithm.DFS);
    }

    /**
     * Fully-qualified constructor.  All other constructors delegate here.
     *
     * @param lobbyId   existing lobby ID to join, or empty/{@code null} to create a new lobby
     * @param lobbyName desired name for the new lobby; {@code null} is normalised to empty string
     * @param aiCount   number of AI players to add; values below zero are clamped to zero
     * @param width     maze width in cells
     * @param height    maze height in cells
     * @param algorithm maze generation algorithm; {@code null} falls back to {@link GenerationAlgorithm#DFS}
     */
    public JoinLobbyMessage(String lobbyId, String lobbyName, int aiCount, int width, int height,
                            GenerationAlgorithm algorithm) {
        this.lobbyId   = lobbyId   != null ? lobbyId   : "";
        this.lobbyName = lobbyName != null ? lobbyName : "";
        this.aiCount   = Math.max(0, aiCount);
        this.width     = width;
        this.height    = height;
        this.algorithm = algorithm != null ? algorithm : GenerationAlgorithm.DFS;
    }

    /**
     * Returns the target lobby ID, or an empty string if this is a creation request.
     *
     * @return the lobby ID; never {@code null}
     */
    public String              getLobbyId()   { return lobbyId; }

    /**
     * Returns the desired name for the new lobby.  Meaningless when joining an existing lobby.
     *
     * @return the lobby name; never {@code null}
     */
    public String              getLobbyName() { return lobbyName; }

    /**
     * Returns the number of AI-controlled players to inject into the new lobby.
     * Always {@code >= 0}.
     *
     * @return the AI player count
     */
    public int                 getAiCount()   { return aiCount; }

    /**
     * Returns {@code true} when this message requests the creation of a new lobby
     * (i.e. {@code lobbyId} is empty).
     *
     * @return {@code true} for a creation request, {@code false} for a join request
     */
    public boolean             isCreateNew()  { return lobbyId.isEmpty(); }

    /**
     * Returns the desired maze width in cells.
     *
     * @return maze width
     */
    public int                 getWidth()     { return width; }

    /**
     * Returns the desired maze height in cells.
     *
     * @return maze height
     */
    public int                 getHeight()    { return height; }

    /**
     * Returns the maze generation algorithm to use when creating a new lobby.
     *
     * @return the generation algorithm; never {@code null}
     */
    public GenerationAlgorithm getAlgorithm() { return algorithm; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.JOIN_LOBBY; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes: {@code lobbyId} (UTF), {@code lobbyName} (UTF), {@code aiCount} (int),
     * {@code width} (int), {@code height} (int), {@code algorithm.ordinal()} (byte).</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(lobbyId);
        out.writeUTF(lobbyName);
        out.writeInt(aiCount);
        out.writeInt(width);
        out.writeInt(height);
        out.writeByte(algorithm.ordinal());
    }

    /**
     * Reads a {@code JoinLobbyMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static JoinLobbyMessage read(DataInputStream in) throws IOException {
        String lobbyId   = in.readUTF();
        String lobbyName = in.readUTF();
        int    aiCount   = in.readInt();
        int    width     = in.readInt();
        int    height    = in.readInt();
        int    algoOrd   = in.readUnsignedByte();
        // Fall back to DFS if the ordinal is out of range (e.g. older client version)
        GenerationAlgorithm algo = algoOrd < GenerationAlgorithm.values().length
                ? GenerationAlgorithm.values()[algoOrd]
                : GenerationAlgorithm.DFS;
        return new JoinLobbyMessage(lobbyId, lobbyName, aiCount, width, height, algo);
    }
}
