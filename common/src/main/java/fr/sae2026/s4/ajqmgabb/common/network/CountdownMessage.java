package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Serveur → clients : secondes restantes avant le lancement de la partie. */
public class CountdownMessage extends Message {

    private final int secondsLeft;

    public CountdownMessage(int secondsLeft) {
        this.secondsLeft = secondsLeft;
    }

    public int getSecondsLeft() { return secondsLeft; }

    @Override
    public MessageType getType() { return MessageType.COUNTDOWN; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeByte(secondsLeft);
    }

    static CountdownMessage read(DataInputStream in) throws IOException {
        return new CountdownMessage(in.readUnsignedByte());
    }
}
