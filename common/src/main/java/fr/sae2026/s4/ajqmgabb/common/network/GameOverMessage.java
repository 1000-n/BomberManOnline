package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Server → Client: signals the end of a game session, carrying the outcome.
 *
 * <p>The server broadcasts this message to all remaining clients (and their spectators) once
 * the game loop determines a terminal condition: either a single player is left alive, or a
 * timeout has elapsed with no survivors.  Clients should stop the game loop on receipt and
 * display a results screen.</p>
 *
 * <p>Wire format (after the type byte):
 * <pre>
 *   int  winnerId     — server-assigned ID of the winning player, or -1 in case of a draw
 *   UTF  winnerPseudo — display name of the winner, or an empty string for a draw
 * </pre>
 * </p>
 *
 * @see MessageType#GAME_OVER
 */
public class GameOverMessage extends Message {

    private final int    winnerId;
    private final String winnerPseudo;

    /**
     * Constructs a {@code GameOverMessage}.
     *
     * @param winnerId     the server-assigned ID of the winner, or {@code -1} for a draw
     * @param winnerPseudo the winner's display name; {@code null} is normalised to an empty string
     */
    public GameOverMessage(int winnerId, String winnerPseudo) {
        this.winnerId     = winnerId;
        this.winnerPseudo = winnerPseudo != null ? winnerPseudo : "";
    }

    /**
     * Returns the server-assigned ID of the winning player.
     * Returns {@code -1} when the game ended in a draw (all players died simultaneously
     * or the time limit was reached with no survivors).
     *
     * @return the winner's player ID, or {@code -1} for a draw
     */
    public int    getWinnerId()     { return winnerId; }

    /**
     * Returns the display name of the winning player.
     * Returns an empty string when the game ended in a draw.
     *
     * @return the winner's pseudo, never {@code null}
     */
    public String getWinnerPseudo() { return winnerPseudo; }

    /** {@inheritDoc} */
    @Override
    public MessageType getType() { return MessageType.GAME_OVER; }

    /**
     * {@inheritDoc}
     *
     * <p>Writes {@code winnerId} (int) then {@code winnerPseudo} (UTF string).</p>
     *
     * @param out the output stream to write to
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeInt(winnerId);
        out.writeUTF(winnerPseudo);
    }

    /**
     * Reads a {@code GameOverMessage} from the stream.
     * Called internally by {@link Message#readFrom(DataInputStream)}.
     *
     * @param in the input stream positioned immediately after the type byte
     * @return the fully deserialised message
     * @throws IOException if an I/O error occurs or if the stream ends prematurely
     */
    static GameOverMessage read(DataInputStream in) throws IOException {
        return new GameOverMessage(in.readInt(), in.readUTF());
    }
}
