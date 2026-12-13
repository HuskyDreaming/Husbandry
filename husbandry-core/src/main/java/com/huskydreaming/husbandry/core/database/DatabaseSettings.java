package com.huskydreaming.husbandry.core.database;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import lombok.With;

/**
 * Which database Husbandry uses, and how to reach it.
 *
 * @param type        the kind of database
 * @param file        SQLite only: the database file, relative to the plugin's folder
 * @param host        MySQL, MariaDB and PostgreSQL only, as are the settings after it
 * @param port        0 for the database's usual port
 * @param database    the database's name on the server
 * @param username    the account Husbandry signs in with
 * @param password    the account's password. Left out of {@link #toString()}, so settings can be logged.
 * @param tablePrefix put in front of every table name, so several servers or plugins can share one database. For
 *                    servers that share one studbook, give them the same database and prefix.
 * @param pool        how many connections to keep open
 * @param properties  extra settings for the database driver, such as {@code sslMode}
 */
@With
public record DatabaseSettings(
        DatabaseType type,
        String file,
        String host,
        int port,
        String database,
        String username,
        String password,
        String tablePrefix,
        PoolSettings pool,
        Map<String, String> properties) {

    // Declared before DEFAULT, which needs it to check its own prefix.
    /** Lowercase letters, digits and underscores, so the prefix is safe in every database's table names. */
    private static final Pattern TABLE_PREFIX = Pattern.compile("[a-z0-9_]{0,32}");

    /** A SQLite file in the plugin's folder: works with no setup. */
    public static final DatabaseSettings DEFAULT = new DatabaseSettings(DatabaseType.SQLITE, "husbandry.db",
            "localhost", 0, "husbandry", "husbandry", "", "husbandry_", PoolSettings.DEFAULT, Map.of());

    public DatabaseSettings {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(database, "database");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(tablePrefix, "tablePrefix");
        Objects.requireNonNull(pool, "pool");
        properties = Map.copyOf(properties);
        if (type == DatabaseType.SQLITE && file.isBlank()) {
            throw new IllegalArgumentException("SQLite needs a file name");
        }
        if (port < 0 || port > 65_535) {
            throw new IllegalArgumentException("The port must be from 1 to 65535, or 0 for the usual one, not " + port);
        }
        if (!TABLE_PREFIX.matcher(tablePrefix).matches()) {
            throw new IllegalArgumentException("The table prefix may only use a-z, 0-9 and _, up to 32 of them, not '"
                    + tablePrefix + "'");
        }
    }

    /** The port to connect to: the one set, or the database's usual one. */
    public int portOrDefault() {
        return port == 0 ? type.defaultPort() : port;
    }

    @Override
    public String toString() {
        return "DatabaseSettings[type=" + type + ", file=" + file + ", host=" + host + ", port=" + port
                + ", database=" + database + ", username=" + username + ", password=" + (password.isEmpty() ? "" : "***")
                + ", tablePrefix=" + tablePrefix + ", pool=" + pool + ", properties=" + properties.keySet() + "]";
    }
}
