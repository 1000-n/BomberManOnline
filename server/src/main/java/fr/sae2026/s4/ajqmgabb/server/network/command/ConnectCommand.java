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

/** Commande CONNECT : enregistre le pseudo et renvoie la liste des salons. */
public class ConnectCommand implements MessageCommand {

    private static final AtomicInteger ID_COUNTER = new AtomicInteger(1);

    @Override
    public void execute(Message message, ClientHandler sender) {
        ConnectMessage msg = (ConnectMessage) message;
        sender.setClientId(ID_COUNTER.getAndIncrement());
        sender.setPseudo(msg.getPseudo());
        Logger.getInstance().info("Joueur connecté : " + msg.getPseudo()
                + " (id=" + sender.getClientId() + ")");

        List<Lobby> lobbies = sender.getServer().getLobbyManager().getLobbies();
        List<LobbyListMessage.LobbyEntry> entries = lobbies.stream()
                .map(l -> new LobbyListMessage.LobbyEntry(
                        l.getId(), l.getName(), l.getPlayerCount(), l.getMaxPlayers()))
                .collect(Collectors.toList());
        sender.send(new LobbyListMessage(entries));
    }
}
