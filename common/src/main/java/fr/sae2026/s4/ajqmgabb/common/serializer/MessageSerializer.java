package fr.sae2026.s4.ajqmgabb.common.serializer;

import fr.sae2026.s4.ajqmgabb.common.dto.NetworkMessage;
import fr.sae2026.s4.ajqmgabb.common.dto.PlayerInitDTO;
import fr.sae2026.s4.ajqmgabb.common.dto.PlayerUpdateDTO;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Serialiseur/désérialiseur binaire des messages réseau.
 *
 * Format d'un message sur le flux :
 *   [1 octet : type] [champs selon le type]
 *
 * Type 1 — PlayerInitDTO
 *   [int id] [UTF pseudo] [int skinId] [double x] [double y] [int health]
 *
 * Type 2 — PlayerUpdateDTO
 *   [int id] [double x] [double y]
 */
public class MessageSerializer {

    private MessageSerializer() {}

    // ------------------------------------------------------------------ //
    //  Sérialisation                                                       //
    // ------------------------------------------------------------------ //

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
            default -> throw new IOException("Type de message inconnu : " + message.getType());
        }

        out.flush();
    }

    // ------------------------------------------------------------------ //
    //  Désérialisation                                                     //
    // ------------------------------------------------------------------ //

    public static NetworkMessage deserialize(DataInputStream in) throws IOException {
        int type = in.readUnsignedByte();

        return switch (type) {
            case 1 -> {
                int id          = in.readInt();
                String pseudo   = in.readUTF();
                int skinId      = in.readInt();
                double x        = in.readDouble();
                double y        = in.readDouble();
                int health      = in.readInt();
                yield new PlayerInitDTO(id, pseudo, skinId, x, y, health);
            }
            case 2 -> {
                int id    = in.readInt();
                double x  = in.readDouble();
                double y  = in.readDouble();
                yield new PlayerUpdateDTO(id, x, y);
            }
            default -> throw new IOException("Type de message inconnu : " + type);
        };
    }
}
