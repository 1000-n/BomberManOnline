package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * État WAITING : le salon accepte des joueurs et gère les prêts.
 * Transition vers {@link StartingState} quand tous les joueurs sont prêts.
 */
public class WaitingState extends LobbyState {

    public WaitingState(Lobby lobby) {
        super(lobby);
    }

    @Override
    public boolean onAddPlayer(ClientHandler player) {
        if (lobby.getPlayers().size() >= Lobby.MAX_PLAYERS) return false;
        lobby.getPlayers().add(player);
        return true;
    }

    @Override
    public void onPlayerRemoved(ClientHandler player) {
        lobby.removeFromReady(player);
    }

    @Override
    public boolean onToggleReady(ClientHandler player) {
        boolean nowReady;
        if (lobby.isReady(player)) {
            lobby.removeFromReady(player);
            nowReady = false;
        } else {
            lobby.addToReady(player);
            nowReady = true;
        }
        if (nowReady && lobby.allReady()) {
            lobby.transitionTo(new StartingState(lobby));
        }
        return nowReady;
    }

    @Override
    public String label() { return "WAITING"; }
}
