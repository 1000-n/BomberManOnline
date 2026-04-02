package fr.sae2026.s4.ajqmgabb.server.network.command;

import fr.sae2026.s4.ajqmgabb.common.network.Message;
import fr.sae2026.s4.ajqmgabb.common.utils.logger.Logger;
import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.lobby.Lobby;
import fr.sae2026.s4.ajqmgabb.server.lobby.LobbyState;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Handles {@link fr.sae2026.s4.ajqmgabb.common.network.MessageType#GAME_INIT_ACK} messages.
 * <p>
 * Each client must acknowledge the {@link fr.sae2026.s4.ajqmgabb.common.network.GameInitMessage}
 * before the game loop starts. This prevents the server from advancing before all clients have
 * loaded the map.
 * <p>
 * When all ACKs are received (checked inside {@link Lobby#recordAck}), the lobby transitions to
 * {@link LobbyState#IN_GAME}, the lobby list is refreshed for spectators, and the
 * {@link GameSession} thread is started.
 */
public class GameInitAckCommand implements MessageCommand {

    @Override
    public void execute(Message message, ClientHandler sender) {
        Lobby lobby = sender.getServer().getLobbyManager().getLobby(sender.getLobbyId());
        // Guard: ignore stale ACKs that arrive after a timeout has already reset the lobby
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