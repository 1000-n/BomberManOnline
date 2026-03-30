package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.LobbyListMessage;
import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyManager;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

import java.util.stream.Collectors;

/**
 * Commande LEAVE_LOBBY : retire le joueur de son salon courant.
 * Diffuse le nouvel état du salon aux membres restants,
 * puis renvoie la liste des salons au joueur qui part.
 */
public class LeaveLobbyCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        String lobbyId = sender.getLobbyId();
        if (lobbyId == null) return;

        LobbyManager manager = sender.getServer().getLobbyManager();
        Lobby        lobby   = manager.getLobby(lobbyId);

        if (lobby != null) {
            lobby.removePlayer(sender);
            Logger.getInstance().info(sender.getPseudo() + " a quitté : " + lobby.getName());

            if (lobby.getPlayerCount() == 0) {
                manager.removeLobby(lobbyId);
                Logger.getInstance().info("Salon supprimé (vide) : " + lobby.getName());
            } else {
                lobby.broadcast(lobby.buildUpdateMessage());
            }
        }

        sender.setLobbyId(null);

        // Renvoyer la liste des salons au client qui vient de partir
        sender.send(new LobbyListMessage(
                manager.getLobbies().stream()
                        .map(l -> new LobbyListMessage.LobbyEntry(
                                l.getId(), l.getName(), l.getPlayerCount(), l.getMaxPlayers()))
                        .collect(Collectors.toList())));
    }
}