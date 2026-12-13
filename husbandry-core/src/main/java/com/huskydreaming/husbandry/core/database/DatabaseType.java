package com.huskydreaming.husbandry.core.database;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/** The kinds of database Husbandry can keep its data in. */
public enum DatabaseType {

    /** A file in the plugin's folder. Needs no setup, but only one server can use it. */
    SQLITE("SQLite", "org.sqlite.JDBC", 0, "sqlite"),

    /** MySQL 8.0.19 or later. */
    MYSQL("MySQL", "com.mysql.cj.jdbc.Driver", 3306, "mysql"),

    /** MariaDB 10.2 or later. It shares MySQL's table definitions. */
    MARIADB("MariaDB", "org.mariadb.jdbc.Driver", 3306, "mysql"),

    /** PostgreSQL. */
    POSTGRESQL("PostgreSQL", "org.postgresql.Driver", 5432, "postgresql");

    private final String displayName;
    private final String driverClass;
    private final int defaultPort;
    private final String migrationFolder;

    DatabaseType(String displayName, String driverClass, int defaultPort, String migrationFolder) {
        this.displayName = displayName;
        this.driverClass = driverClass;
        this.defaultPort = defaultPort;
        this.migrationFolder = migrationFolder;
    }

    /** The name used in config files and JDBC URLs, such as {@code mariadb}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Finds a type by its {@link #id()}, ignoring case. */
    public static Optional<DatabaseType> fromId(String id) {
        return Arrays.stream(values()).filter(type -> type.id().equalsIgnoreCase(id.strip())).findFirst();
    }

    /** Every {@link #id()}, for error messages: {@code sqlite, mysql, mariadb or postgresql}. */
    public static String ids() {
        var ids = Arrays.stream(values()).map(DatabaseType::id).toList();
        return String.join(", ", ids.subList(0, ids.size() - 1)) + " or " + ids.getLast();
    }

    public String displayName() {
        return displayName;
    }

    /** The JDBC driver's class, which HikariCP loads by name. */
    public String driverClass() {
        return driverClass;
    }

    /** The port the database usually listens on. 0 for SQLite, which has none. */
    public int defaultPort() {
        return defaultPort;
    }

    /** The resource folder with this type's migrations. MySQL and MariaDB share one. */
    String migrationFolder() {
        return migrationFolder;
    }

    /** Whether a failed schema change can be rolled back. MySQL and MariaDB commit each table change at once. */
    boolean rollsBackSchemaChanges() {
        return this == SQLITE || this == POSTGRESQL;
    }

    /**
     * An insert that replaces the row with the same key if there already is one. Its parameters are the columns, in
     * order.
     */
    public String upsert(String table, List<String> columns, String key) {
        var names = String.join(", ", columns);
        var values = String.join(", ", Collections.nCopies(columns.size(), "?"));
        var updated = columns.stream().filter(column -> !column.equals(key)).toList();
        return switch (this) {
            case SQLITE, POSTGRESQL -> "INSERT INTO %s (%s) VALUES (%s) ON CONFLICT (%s) DO UPDATE SET %s"
                    .formatted(table, names, values, key, assignments(updated, "excluded.%s"));
            // The row alias replaced VALUES() in MySQL 8.0.19, which deprecates VALUES() here.
            case MYSQL -> "INSERT INTO %s (%s) VALUES (%s) AS incoming ON DUPLICATE KEY UPDATE %s"
                    .formatted(table, names, values, assignments(updated, "incoming.%s"));
            // MariaDB has no row alias.
            case MARIADB -> "INSERT INTO %s (%s) VALUES (%s) ON DUPLICATE KEY UPDATE %s"
                    .formatted(table, names, values, assignments(updated, "VALUES(%s)"));
        };
    }

    private static String assignments(List<String> columns, String newValue) {
        return columns.stream()
                .map(column -> column + " = " + newValue.formatted(column))
                .collect(Collectors.joining(", "));
    }
}
