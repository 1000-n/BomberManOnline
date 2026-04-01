package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyState;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Commande GAME_INIT_ACK : enregistre l'accusé de réception.
 * Quand tous les ACK sont reçus, la partie peut démarrer.
 */
public class GameInitAckCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        if (lobby == null || lobby.getState() != LobbyState.STARTING) return;

        Logger.getInstance().info("ACK reçu de " + sender.getPseudo());
        boolean allAcked = lobby.recordAck(sender);

        if (allAcked) {
            lobby.setState(LobbyState.IN_GAME);
            Logger.getInstance().info(
                    "Tous les ACK reçus — partie démarrée : « " + lobby.getName() + " »");
            sender.getServer().broadcastLobbyList();
            GameSession session = lobby.getGameSession();
            if (session != null) session.start();
        }
    }
}