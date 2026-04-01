package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.server.game.GameSession;
import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * État IN_GAME : une partie est en cours.
 * Toutes les tentatives d'ajout / de prêt sont ignorées.
 * Transition vers {@link WaitingState} à la fin de la partie.
 */
public class InGameState extends LobbyState {

    public InGameState(Lobby lobby) {
        super(lobby);
    }

    @Override
    public void onEnter() {
        GameSession session = lobby.getGameSession();
        if (session != null) session.start();
        lobby.getServer().broadcastLobbyList();
    }

    @Override
    public void onPlayerRemoved(ClientHandler player) {
        // Le joueur a quitté en cours de partie : on ne touche pas à l'état du salon,
        // la GameSession gère son absence (mort immédiate ou simple déconnexion).
    }

    @Override
    public void onGameEnd() {
        lobby.clearReadyAndAcked();
        lobby.setGameSession(null);
        lobby.transitionTo(new WaitingState(lobby));
        lobby.getServer().broadcastLobbyList();
    }

    @Override
    public String label() { return "IN_GAME"; }
}
