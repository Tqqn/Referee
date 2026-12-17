package dev.tqqn.referee.arena.types;

import dev.tqqn.referee.arena.AbstractArena;
import dev.tqqn.referee.arena.config.ArenaConfig;
import dev.tqqn.referee.arena.config.ArenaConfigStore;
import dev.tqqn.referee.arena.config.FileArenaConfigStore;
import dev.tqqn.referee.arena.internal.ArenaFiles;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

/**
 * @author Tqqn (tqqn.dev)
 * Created on 05/11/2026
 */
public class TemplateArena extends AbstractArena {

    public static final String CONFIG_FILE = "arena.yml";

    private final Path template;
    private final ArenaConfigStore configs;

    public TemplateArena(Plugin plugin, Path template, String worldName, ArenaConfigStore configs) {
        super(plugin, worldName, template.getFileName().toString());
        this.template = template;
        this.configs = configs;
    }

    public TemplateArena(Plugin plugin, Path template, String worldName) {
        this(plugin, template, worldName, new FileArenaConfigStore(template.getParent()));
    }

    /** Picks a random map folder inside {@code mapsDir}, e.g. plugins/YourGame/maps. */
    public static TemplateArena random(Plugin plugin, Path mapsDir, ArenaConfigStore configs) {
        final List<Path> maps;
        try (Stream<Path> children = Files.list(mapsDir)) {
            maps = children.filter(Files::isDirectory).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Can't read maps folder " + mapsDir, e);
        }
        if (maps.isEmpty()) throw new IllegalStateException("No maps in " + mapsDir);
        return new TemplateArena(plugin, maps.get(ThreadLocalRandom.current().nextInt(maps.size())), "arena", configs);
    }

    public static TemplateArena random(Plugin plugin, Path mapsDir) {
        return random(plugin, mapsDir, new FileArenaConfigStore(mapsDir));
    }

    @Override
    protected CompletableFuture<World> createWorld() {
        if (!Files.isDirectory(template)) {
            return CompletableFuture.failedFuture(new IllegalStateException("Template " + template + " does not exist"));
        }
        final Path target = worldFolder();
        final Path dimension = dimensionFolder();
        return CompletableFuture
                .supplyAsync(() -> {
                    deleteWorldFiles(target, dimension);
                    ArenaFiles.copy(template, target);
                    final YamlConfiguration yaml = configs.load(template.getFileName().toString());
                    return yaml == null ? ArenaConfig.empty(getName()) : ArenaConfig.parse(yaml, getName());
                }, ArenaFiles.async(plugin))
                .thenApplyAsync(config -> {
                    setName(config.name());
                    putPoints(config.points());
                    setData(config.data());
                    final World world = new WorldCreator(worldName).createWorld();
                    if (world == null) throw new IllegalStateException("Failed to load world " + worldName);
                    world.setAutoSave(false);
                    return world;
                }, ArenaFiles.main(plugin));
    }
}