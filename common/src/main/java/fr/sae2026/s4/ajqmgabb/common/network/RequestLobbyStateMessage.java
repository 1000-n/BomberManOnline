package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Client → Serveur : demande l'état courant du salon.
 * Envoyé par le WaitingRoomController à son initialisation
 * pour synchroniser l'affichage après un retour de partie.
 */
public class RequestLobbyStateMessage extends Message {

    @Override
    public MessageType getType() { return MessageType.REQUEST_LOBBY_STATE; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        // pas de données
    }

    static RequestLobbyStateMessage read(DataInputStream in) {
        return new RequestLobbyStateMessage();
    }
}
