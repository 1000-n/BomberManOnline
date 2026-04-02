package fr.sae2026.s4.ajqmgabb.common.serializer;

import fr.sae2026.s4.ajqmgabb.common.dto.NetworkMessage;
import fr.sae2026.s4.ajqmgabb.common.dto.PlayerInitDTO;
import fr.sae2026.s4.ajqmgabb.common.dto.PlayerUpdateDTO;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Binary serializer and deserializer for network messages.
 * <p>
 * Using a binary format rather than plain text (JSON/XML) reduces payload size
 * and makes the protocol harder to reverse-engineer without knowledge of the class structure.
 * </p>
 * <p>
 * Wire format for each message:
 * <pre>
 *   [1 byte : type] [fields depending on type]
 * </pre>
 * Type 1 — {@link PlayerInitDTO}:
 * <pre>
 *   [int id] [UTF pseudo] [int skinId] [double x] [double y] [int health]
 * </pre>
 * Type 2 — {@link PlayerUpdateDTO}:
 * <pre>
 *   [int id] [double x] [double y]
 * </pre>
 * </p>
 */
public class MessageSerializer {

    /** Non-instantiable utility class. */
    private MessageSerializer() {}

    // ------------------------------------------------------------------ //
    //  Serialization                                                       //
    // ------------------------------------------------------------------ //

    /**
     * Serializes a {@link NetworkMessage} to the given output stream in binary format.
     * The first byte written is the message type, followed by the message's fields
     * in the order defined by the wire format above.
     *
     * @param message the message to serialize
     * @param out     the output stream to write to
     * @throws IOException if an I/O error occurs or the message type is unknown
     */
    public static void serialize(NetworkMessage message, DataOutputStream out) throws IOException {
        out.writeByte(message.getType());

        switch (message.getType()) {
            case 1 -> {
                PlayerInitDTO dto = (PlayerInitDTO) message;
                out.writeInt(dto.getId());
                out.writeUTF(dto.getPseudo());
                out.writeInt(dto.getSkinId());
                out.writeDouble(dto.getInitialX());
                out.writeDouble(dto.getInitialY());
                out.writeInt(dto.getInitialHealth());
            }
            case 2 -> {
                PlayerUpdateDTO dto = (PlayerUpdateDTO) message;
                out.writeInt(dto.getId());
                out.writeDouble(dto.getX());
                out.writeDouble(dto.getY());
            }
            default -> throw new IOException("Unknown message type: " + message.getType());
        }

        out.flush();
    }

    // ------------------------------------------------------------------ //
    //  Deserialization                                                     //
    // ------------------------------------------------------------------ //

    /**
     * Reads and deserializes a {@link NetworkMessage} from the given input stream.
     * The first byte read is the message type, which determines how the remaining
     * bytes are interpreted.
     *
     * @param in the input stream to read from
     * @return the deserialized {@link NetworkMessage}
     * @throws IOException if an I/O error occurs or the message type is unknown
     */
    public static NetworkMessage deserialize(DataInputStream in) throws IOException {
        int type = in.readUnsignedByte();

        return switch (type) {
            case 1 -> {
                int id        = in.readInt();
                String pseudo = in.readUTF();
                int skinId    = in.readInt();
                double x      = in.readDouble();
                double y      = in.readDouble();
                int health    = in.readInt();
                yield new PlayerInitDTO(id, pseudo, skinId, x, y, health);
            }
            case 2 -> {
                int id   = in.readInt();
                double x = in.readDouble();
                double y = in.readDouble();
                yield new PlayerUpdateDTO(id, x, y);
            }
            default -> throw new IOException("Unknown message type: " + type);
        };
    }
}