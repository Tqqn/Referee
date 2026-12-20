package dev.tqqn.referee.database;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author Tqqn (tqqn.dev)
 * Created on 20/12/2026
 */
/**
 * A field that {@link MongoDriver#upsertFields} leaves alone: it's read like any other, but only changed with
 * {@link MongoDriver#updateAsync} (e.g. {@code $inc} on a balance that several servers change at once, or a field
 * another server owns). Without it, saving the whole object would overwrite changes made elsewhere.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface SavedSeparately {
}
