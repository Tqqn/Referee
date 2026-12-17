package dev.tqqn.referee.database.adapters;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.util.UUID;

/**
 * @author Tqqn (tqqn.dev)
 * Created on 17/12/2026
 */
public final class UUIDAdapter extends TypeAdapter<UUID> {

    @Override
    public UUID read(JsonReader in) throws IOException {
        if (in.peek() == JsonToken.NULL) {
            in.nextNull();
            return null;
        }
        return UUID.fromString(in.nextString());
    }

    @Override
    public void write(JsonWriter out, UUID uuid) throws IOException {
        if (uuid == null) {
            out.nullValue();
            return;
        }
        out.value(uuid.toString());
    }
}
