package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Bidirectionnel : message de chat dans un salon ou en partie. */
public class ChatMessage extends Message {

    private final String senderPseudo;
    private final String content;

    public ChatMessage(String senderPseudo, String content) {
        this.senderPseudo = senderPseudo;
        this.content      = content;
    }

    public String getSenderPseudo() { return senderPseudo; }
    public String getContent()      { return content; }

    @Override
    public MessageType getType() { return MessageType.CHAT_MESSAGE; }

    @Override
    protected void writeData(DataOutputStream out) throws IOException {
        out.writeUTF(senderPseudo);
        out.writeUTF(content);
    }

    static ChatMessage read(DataInputStream in) throws IOException {
        return new ChatMessage(in.readUTF(), in.readUTF());
    }
}