package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Client → serveur : le joueur pose une bombe à sa position actuelle. */
public class BombPlaceMessage extends Message {

    @Override
    public MessageType getType() { return MessageType.BOMB_PLACE; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {}

    static BombPlaceMessage read(DataInputStream in) throws IOException {
        return new BombPlaceMessage();
    }
}