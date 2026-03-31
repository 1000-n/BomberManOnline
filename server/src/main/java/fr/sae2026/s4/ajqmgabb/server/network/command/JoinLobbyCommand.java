package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.JoinLobbyMessage;
import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyManager;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.stream.Collectors;

/** Commande JOIN_LOBBY : crée ou rejoint un salon, diffuse la mise à jour. */
public class JoinLobbyCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        JoinLobbyMessage msg     = (JoinLobbyMessage) message;
        LobbyManager     manager = sender.getServer().getLobbyManager();
        Lobby            lobby;

        if (msg.isCreateNew()) {
            String name = msg.getLobbyName().isEmpty()
                    ? sender.getPseudo() + "'s lobby"
                    : msg.getLobbyName();
            lobby = manager.createLobby(name, msg.getAiCount());
            Logger.getInstance().info("Salon créé : " + lobby.getName() + " (" + lobby.getId() + ")"
                    + (msg.getAiCount() > 0 ? " — " + msg.getAiCount() + " IA" : ""));
        } else {
            lobby = manager.getLobby(msg.getLobbyId());
        }

        if (lobby == null || !lobby.addPlayer(sender)) {
            // Salon introuvable ou plein : renvoyer la liste à jour
            sender.send(new LobbyListMessage(
                    manager.getLobbies().stream()
                            .map(l -> new LobbyListMessage.LobbyEntry(
                                    l.getId(), l.getName(), l.getPlayerCount(), l.getMaxPlayers()))
                            .collect(Collectors.toList())));
            return;
        }

        sender.setLobbyId(lobby.getId());
        Logger.getInstance().info(sender.getPseudo() + " a rejoint : " + lobby.getName());
        lobby.broadcast(lobby.buildUpdateMessage());
    }
}
