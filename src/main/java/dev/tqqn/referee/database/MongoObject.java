package dev.tqqn.referee.database;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

/**
 * @author Tqqn (tqqn.dev)
 * Created on 17/12/2026
 */
@Getter
public abstract class MongoObject<K> {

    @SerializedName("_id")
    private final K key;

    protected MongoObject(K key) {
        this.key = key;
    }

    /** Fills in fields that came back null. */
    public void initialize() {
    }
}
