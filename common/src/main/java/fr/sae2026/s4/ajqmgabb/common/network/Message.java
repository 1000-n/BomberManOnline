package fr.sae2026.s4.ajqmgabb.common.network;

import java.io.Serializable;

/**
 * Interface de base pour tous les messages du protocole réseau.
 * Chaque type de message possède sa propre classe qui implémente cette interface.
 * <p>
 * La sérialisation binaire native Java (ObjectOutputStream/ObjectInputStream)
 * est utilisée pour le transport — pas de JSON/XML.
 */
public interface Message extends Serializable {
    MessageType getType();
}
