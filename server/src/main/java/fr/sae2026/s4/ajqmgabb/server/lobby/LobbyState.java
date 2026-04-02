package fr.sae2026.s4.ajqmgabb.server.lobby;

import fr.sae2026.s4.ajqmgabb.server.network.ClientHandler;

/**
 * Patron État — comportement d'un salon selon sa phase de vie.
 *
 * Chaque sous-classe encapsule les opérations autorisées dans son état
 * et déclenche les transitions via {@link Lobby#transitionTo}.
 *
 * <pre>
 *   WaitingState ──(tous prêts)──▶ StartingState ──(tous ACK)──▶ InGameState
 *        ▲                               │                              │
 *        └──────(déprêt / déconnexion)───┘        (fin de partie)──────┘
 * </pre>
 */
public abstract class LobbyState {

    protected final Lobby lobby;

    protected LobbyState(Lobby lobby) {
        this.lobby = lobby;
    }

    // -----------------------------------------------------------------------
    // Hooks — redéfinir uniquement ce qui est pertinent dans chaque état.
    // Valeurs par défaut : opérations refusées / ignorées.
    // -----------------------------------------------------------------------

    /** Tente d'ajouter un joueur. @return true si accepté. */
    public boolean onAddPlayer(ClientHandler player) { return false; }

    /** Appelé après qu'un joueur a été retiré de la liste. */
    public void onPlayerRemoved(ClientHandler player) {}

    /**
     * Bascule l'état prêt d'un joueur.
     * @return true si le joueur est maintenant prêt.
     */
    public boolean onToggleReady(ClientHandler player) { return false; }

    /** Enregistre un accusé de réception de GAME_INIT. */
    public void onAck(ClientHandler player) {}

    /** Appelé juste après que cet état est devenu actif (via {@link Lobby#transitionTo}). */
    public void onEnter() {}

    /** Fin de partie — remet le salon en WAITING. */
    public void onGameEnd() {}

    /** Libellé court pour les logs. */
    public abstract String label();
}
