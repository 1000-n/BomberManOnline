package fr.sae2026.s4.ajqmgabb.client.network;

import fr.sae2026.s4.ajqmgabb.common.network.Message;

/**
 * Interface defining the contract for the <b>Observer design pattern</b> within the network layer.
 * <p>
 * Any JavaFX controller or game component that needs to react to incoming server data
 * must implement this interface and register itself with the {@link NetworkManager}.
 * <p>
 * <b>Thread Safety Guarantee:</b> Even though the network socket listens for messages on
 * a background daemon thread, the {@code NetworkManager} guarantees that the callbacks
 * defined in this interface will always be executed on the main <b>JavaFX Application Thread</b>
 * (via {@code Platform.runLater()}). This ensures that controllers can safely update UI
 * elements (like lists, labels, or canvases) without throwing a {@code NotOnFXThreadException}.
 */
public interface NetworkObserver {

    /**
     * Triggered every time a complete, valid TCP message is received from the server.
     * Implementing classes usually use {@code instanceof} checks or a {@code switch}
     * on the message type to filter and process only the data they care about.
     *
     * @param message The deserialized network message object.
     */
    void onMessage(Message message);

    /**
     * Triggered when the TCP connection to the server is unexpectedly lost or formally closed.
     * <p>
     * <b>Pedagogical Note:</b> This method uses the {@code default} keyword (introduced in Java 8).
     * This allows us to provide an empty default implementation. Therefore, classes that implement
     * {@code NetworkObserver} are only forced to implement {@code onMessage}, and can optionally
     * override this method only if they actually need to handle disconnection events
     * (like showing an error popup or returning to the main menu).
     */
    default void onDisconnected() {}
}