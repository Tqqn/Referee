package dev.tqqn.referee.arena.config;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import dev.tqqn.referee.database.MongoDriver;
import org.bson.Document;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @author Tqqn (tqqn.dev)
 * Created on 17/12/2026
 */
public final class MongoArenaConfigStore implements ArenaConfigStore {

    public static final String COLLECTION = "maps";

    private final MongoCollection<Document> maps;

    public MongoArenaConfigStore(MongoDriver driver) {
        this.maps = driver.getDatabase().getCollection(COLLECTION);
    }

    @Override
    public @Nullable YamlConfiguration load(String map) {
        final Document document = maps.find(Filters.eq("_id", map)).first();
        if (document == null) return null;
        document.remove("_id");
        final YamlConfiguration config = new YamlConfiguration();
        try {
            config.loadFromString(document.toJson());   // JSON is YAML too
        } catch (InvalidConfigurationException e) {
            throw new IllegalStateException("Map config '" + map + "' in MongoDB isn't valid", e);
        }
        return config;
    }

    @Override
    public void save(String map, YamlConfiguration config) {
        final Document document = new Document(plain(config));
        document.put("_id", map);
        maps.replaceOne(Filters.eq("_id", map), document, new ReplaceOptions().upsert(true));
    }

    /** One {@code $set} (or {@code $unset}): what other servers saved in the same map stays. */
    @Override
    public void set(String map, String path, @Nullable Object value) {
        maps.updateOne(Filters.eq("_id", map),
                value == null ? Updates.unset(path) : Updates.set(path, value instanceof ConfigurationSection section ? plain(section) : value),
                new UpdateOptions().upsert(true));
    }

    /** Config sections to plain maps; lists, numbers and strings stay as they are. */
    private static Map<String, Object> plain(ConfigurationSection section) {
        final Map<String, Object> map = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            final Object value = section.get(key);
            map.put(key, value instanceof ConfigurationSection child ? plain(child) : value);
        }
        return map;
    }
}
