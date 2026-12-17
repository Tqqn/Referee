package dev.tqqn.referee.arena.config;

import dev.tqqn.referee.arena.types.TemplateArena;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * @author Tqqn (tqqn.dev)
 * Created on 17/12/2026
 */
public final class FileArenaConfigStore implements ArenaConfigStore {

    private final Path mapsDir;

    public FileArenaConfigStore(Path mapsDir) {
        this.mapsDir = mapsDir;
    }

    @Override
    public @Nullable YamlConfiguration load(String map) {
        final Path file = file(map);
        return Files.isRegularFile(file) ? YamlConfiguration.loadConfiguration(file.toFile()) : null;
    }

    @Override
    public void save(String map, YamlConfiguration config) {
        try {
            Files.createDirectories(mapsDir.resolve(map));
            config.save(file(map).toFile());
        } catch (IOException e) {
            throw new UncheckedIOException("Can't write " + file(map), e);
        }
    }

    private Path file(String map) {
        return mapsDir.resolve(map).resolve(TemplateArena.CONFIG_FILE);
    }
}
