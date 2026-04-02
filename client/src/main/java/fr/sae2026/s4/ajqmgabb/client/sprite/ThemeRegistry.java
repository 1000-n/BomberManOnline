package fr.sae2026.s4.ajqmgabb.client.sprite;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A Singleton registry that manages and provides access to all available visual themes.
 * <p>
 * This class implements the <b>Registry Pattern</b>. It centralizes the instantiation and
 * selection of different {@link ThemePack} implementations (Classic, Jacquier, Porcq).
 * By using this registry, the UI menus can dynamically list all available themes without
 * knowing their internal logic.
 * <p>
 * <b>Important Architectural Note:</b> The active theme is "snapshotted" by the
 * {@link fr.sae2026.s4.ajqmgabb.client.render.GameRenderer} when a match starts.
 * Therefore, changing the selected theme in this registry while a game is currently
 * running will have no effect until the next match begins.
 */
public final class ThemeRegistry {

    private static ThemeRegistry instance;

    /** * A map of all registered theme packs.
     * <b>Pedagogical Note:</b> We use {@link LinkedHashMap} instead of a standard HashMap
     * to preserve the insertion order. This ensures that themes always appear in the same
     * predictable order in the settings dropdown menu.
     */
    private final Map<String, ThemePack> packs = new LinkedHashMap<>();

    /** The ID of the currently selected theme. Defaults to "default". */
    private String currentId = "default";

    /**
     * Private constructor to enforce the Singleton pattern.
     * It automatically registers the built-in themes upon the first initialization.
     */
    private ThemeRegistry() {
        register(new DefaultThemePack());
        register(new JacquierThemePack());
        register(new PorcqThemePack());
    }

    /**
     * Retrieves the unique global instance of the ThemeRegistry.
     * This method is {@code synchronized} to ensure thread safety, preventing
     * multiple instances from being created if two threads access it simultaneously
     * during startup.
     *
     * @return The Singleton instance of the registry.
     */
    public static synchronized ThemeRegistry getInstance() {
        if (instance == null) instance = new ThemeRegistry();
        return instance;
    }

    /**
     * Adds a new theme pack to the internal registry.
     * @param pack The ThemePack implementation to register.
     */
    private void register(ThemePack pack) {
        packs.put(pack.id(), pack);
    }

    /**
     * Retrieves the ThemePack currently marked as active.
     *
     * @return The currently selected ThemePack. If the selection is invalid,
     * it falls back to the first registered theme to ensure it never returns null.
     */
    public ThemePack current() {
        return packs.getOrDefault(currentId, packs.values().iterator().next());
    }

    /**
     * Sets the active theme by its unique identifier.
     * If the provided ID does not exist in the registry, the command is ignored.
     *
     * @param id The programmatic ID of the theme (e.g., "porcq").
     */
    public void select(String id) {
        if (packs.containsKey(id)) {
            currentId = id;
        }
    }

    /**
     * Returns an immutable list of all registered themes.
     * This is useful for populating JavaFX ComboBoxes or other UI selection elements.
     *
     * @return A read-only List containing all available ThemePack instances.
     */
    public List<ThemePack> all() {
        return List.copyOf(packs.values());
    }
}