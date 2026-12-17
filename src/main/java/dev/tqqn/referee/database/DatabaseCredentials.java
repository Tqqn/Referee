package dev.tqqn.referee.database;

import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.Nullable;

/**
 * @author Tqqn (tqqn.dev)
 * Created on 17/12/2026
 */
public record DatabaseCredentials(String host, int port, String database, @Nullable String username,
                                  @Nullable String password) {

    /**
     * Reads host, port, database, username and password from this section (e.g. "database" in config.yml).
     * Null when the section is missing or has no host: the game then runs without a database.
     */
    public static @Nullable DatabaseCredentials from(@Nullable ConfigurationSection section) {
        if (section == null || section.getString("host", "").isBlank()) return null;
        return new DatabaseCredentials(section.getString("host"), section.getInt("port", 27017),
                section.getString("database", "minigames"), blankToNull(section.getString("username")),
                blankToNull(section.getString("password")));
    }

    private static @Nullable String blankToNull(@Nullable String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
