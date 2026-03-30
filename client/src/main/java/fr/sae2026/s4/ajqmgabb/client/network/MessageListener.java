package fr.sae2026.s4.ajqmgabb.client.network;

import fr.sae2026.s4.ajqmgabb.common.network.Message;

/**
 * Interface observateur du pattern <b>Observateur</b>.
 * Les contrôleurs JavaFX implémentent cette interface pour recevoir les messages du serveur.
 *
 * <p>Usage dans un contrôleur :</p>
 * <pre>{@code
 * NetworkManager.getInstance().addListener(this);
 *
 * @Override
 * public void onMessage(Message message) {
 *     if (message instanceof LobbyListMessage msg) {
 *         Platform.runLater(() -> updateLobbyList(msg.lobbies()));
 *     }
 * }
 * }</pre>
 */
@FunctionalInterface
public interface MessageListener {
    void onMessage(Message message);
}
