package fr.sae2026.s4.ajqmgabb.client.sprite;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Singleton — registre des thèmes visuels disponibles.
 *
 * Usage :
 * <pre>
 *   ThemeRegistry.getInstance().select("jacquier");
 *   ThemePack theme = ThemeRegistry.getInstance().current();
 * </pre>
 *
 * Le thème actif est snapshoté dans {@link fr.sae2026.s4.ajqmgabb.client.render.GameRenderer}
 * à sa construction. Modifier le registre pendant une partie n'a donc aucun effet.
 */
public final class ThemeRegistry {

    private static ThemeRegistry instance;

    private final Map<String, ThemePack> packs = new LinkedHashMap<>();
    private String currentId = "default";

    private ThemeRegistry() {
        register(new DefaultThemePack());
        register(new JacquierThemePack());
        register(new PorcqThemePack());
    }

    public static synchronized ThemeRegistry getInstance() {
        if (instance == null) instance = new ThemeRegistry();
        return instance;
    }

    private void register(ThemePack pack) {
        packs.put(pack.id(), pack);
    }

    /** @return le thème actuellement sélectionné (jamais null). */
    public ThemePack current() {
        return packs.getOrDefault(currentId, packs.values().iterator().next());
    }

    /** Sélectionne un thème par son identifiant (sans effet si inconnu). */
    public void select(String id) {
        if (packs.containsKey(id)) currentId = id;
    }

    /** @return la liste ordonnée de tous les thèmes enregistrés. */
    public List<ThemePack> all() {
        return List.copyOf(packs.values());
    }
}
