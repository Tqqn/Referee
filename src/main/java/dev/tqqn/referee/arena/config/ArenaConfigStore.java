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

    void save(String map, YamlConfiguration config);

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
        };
    }
}
