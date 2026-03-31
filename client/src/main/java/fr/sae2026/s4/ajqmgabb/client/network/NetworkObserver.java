package fr.sae2026.s4.ajqmgabb.client.network;

import fr.sae2026.s4.ajqmgabb.common.network.Message;

/**
 * Pattern Observateur — interface à implémenter par les contrôleurs JavaFX
 * qui veulent réagir aux messages serveur.
 * Les callbacks sont toujours appelés sur le thread JavaFX (Platform.runLater).
 */
public interface NetworkObserver {

    /** Appelé à chaque message reçu du serveur. */
    void onMessage(Message message);

    /** Appelé quand la connexion est perdue. */
    default void onDisconnected() {}
}