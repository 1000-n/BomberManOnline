package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.ConnectMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Handles {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType#CONNECT} messages.
 * <p>
 * Assigns a server-wide unique client ID (monotonically increasing, thread-safe via
 * {@link AtomicInteger}), stores the player's chosen pseudo, and immediately sends
 * back the current lobby list so the client can display the main menu.
 */
public class ConnectCommand implements MessageCommand {

    /** Shared counter across all handler threads; {@link AtomicInteger} avoids synchronisation. */
    private static final AtomicInteger ID_COUNTER = new AtomicInteger(1);

    @Override
    public void execute(Message message, ClientHandler sender) {
        ConnectMessage msg = (ConnectMessage) message;
        sender.setClientId(ID_COUNTER.getAndIncrement());
        sender.setPseudo(msg.getPseudo());
        Logger.getInstance().info("Joueur connecté : " + msg.getPseudo()
                + " (id=" + sender.getClientId() + ")");
        // Send the lobby list immediately so the client can display the main menu
        sender.send(sender.getServer().getLobbyManager().buildLobbyListMessage());
    }
}
