package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

public interface Command {
    void execute(Message msg, ClientHandler handler);
}