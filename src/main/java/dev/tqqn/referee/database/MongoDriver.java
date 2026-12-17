package dev.tqqn.referee.database;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.UpdateOptions;
import dev.tqqn.referee.database.adapters.UUIDAdapter;
import lombok.Getter;
import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;
import org.jetbrains.annotations.Nullable;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.mongodb.client.model.Filters.eq;
import static java.util.Objects.requireNonNull;

/**
 * @author Tqqn (tqqn.dev)
 * Created on 17/12/2026
 */
public final class MongoDriver {

    private static final JsonWriterSettings WRITER_SETTINGS = JsonWriterSettings.builder().outputMode(JsonMode.RELAXED).build();

    private final Logger logger;
    private final MongoClient client;
    @Getter
    private final MongoDatabase database;
    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(UUID.class, new UUIDAdapter())
            .enableComplexMapKeySerialization()
            .create();
    private final ExecutorService executor = Executors.newCachedThreadPool();

    private MongoDriver(Logger logger, MongoClient client, String database) {
        this.logger = logger;
        this.client = client;
        this.database = client.getDatabase(database);
    }

    /** Connects and pings the server, so a wrong host or password fails here and not at the first save. */
    public static MongoDriver connect(DatabaseCredentials credentials, Logger logger) {
        final String uri = credentials.username() == null
                ? "mongodb://" + credentials.host() + ":" + credentials.port()
                : "mongodb+srv://" + encode(credentials.username()) + ":" + encode(credentials.password())
                + "@" + credentials.host() + "/?retryWrites=true&w=majority";
        final MongoDriver driver = new MongoDriver(logger, MongoClients.create(uri), credentials.database());
        try {
            driver.database.runCommand(new Document("ping", 1));
        } catch (RuntimeException e) {
            driver.client.close();
            throw new IllegalStateException("Can't reach MongoDB at " + credentials.host(), e);
        }
        return driver;
    }

    public <O extends MongoObject<?>> @Nullable O read(Class<O> type, Object key) {
        final Document document = collection(type).find(eq("_id", key)).first();
        if (document == null) return null;
        final O object = gson.fromJson(document.toJson(WRITER_SETTINGS), type);
        object.initialize();
        return object;
    }

    public <O extends MongoObject<?>> CompletableFuture<@Nullable O> readAsync(Class<O> type, Object key) {
        return CompletableFuture.supplyAsync(() -> read(type, key), executor);
    }

    /** {@code $set} of every field, upserted: fields only other plugins write stay untouched. */
    public void upsertFields(MongoObject<?> object) {
        final Document document = Document.parse(gson.toJson(object));
        final Object id = document.remove("_id");   // _id can't be part of $set
        collection(object.getClass()).updateOne(eq("_id", id), new Document("$set", document), new UpdateOptions().upsert(true));
    }

    /** Logs instead of throwing when it fails. */
    public CompletableFuture<Void> upsertFieldsAsync(MongoObject<?> object) {
        return CompletableFuture.runAsync(() -> upsertFields(object), executor)
                .exceptionally(e -> {
                    logger.log(Level.SEVERE, "Could not save " + object.getClass().getSimpleName() + " " + object.getKey(), e);
                    return null;
                });
    }

    public MongoCollection<Document> collection(Class<?> type) {
        final MongoItem item = requireNonNull(type.getAnnotation(MongoItem.class),
                type.getSimpleName() + " has no @MongoItem");
        return database.getCollection(item.value());
    }

    /** Waits up to 5 seconds for saves still running, then disconnects. Call from onDisable. */
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) logger.warning("MongoDB: some saves didn't finish in time.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        client.close();
    }

    private static String encode(@Nullable String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
