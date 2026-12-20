package dev.tqqn.referee.arena.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

/**
 * @author Tqqn (tqqn.dev)
 * Created on 17/12/2026
 */
public interface ArenaConfigStore {

    /** The map's config, or null if this store has none for it. */
    @Nullable YamlConfiguration load(String map);

    /** Replaces the map's whole config. Anything another server saved since you loaded it is gone: prefer {@link #set}. */
    void save(String map, YamlConfiguration config);

    /**
     * Changes one path of the map's config (e.g. {@code "points.spawn"}), {@code null} removes it, and leaves the rest
     * as it is in the store, also what other servers saved meanwhile. The default loads, sets and saves, which is
     * fine for a store only one server writes; MongoDB does it as one {@code $set}.
     */
    default void set(String map, String path, @Nullable Object value) {
        final YamlConfiguration config = load(map);
        final YamlConfiguration changed = config != null ? config : new YamlConfiguration();
        changed.set(path, value);
        save(map, changed);
    }

    /**
     * This store first, and {@code fallback} for the maps it doesn't have yet; saves only go here. For moving maps over:
     * {@code mongo.orElse(files)} reads each arena.yml until that map is saved once, from then on Mongo has it.
     */
    default ArenaConfigStore orElse(ArenaConfigStore fallback) {
        final ArenaConfigStore primary = this;
        return new ArenaConfigStore() {
            @Override
            public @Nullable YamlConfiguration load(String map) {
                final YamlConfiguration found = primary.load(map);
                return found != null ? found : fallback.load(map);
            }

            @Override
            public void save(String map, YamlConfiguration config) {
                primary.save(map, config);
            }

            /** A map that's only in the fallback moves over whole first, or the primary would hold just this path. */
            @Override
            public void set(String map, String path, @Nullable Object value) {
                if (primary.load(map) == null) {
                    final YamlConfiguration old = fallback.load(map);
                    if (old != null) {
                        old.set(path, value);
                        primary.save(map, old);
                        return;
                    }
                }
                primary.set(map, path, value);
            }
        };
    }
}
