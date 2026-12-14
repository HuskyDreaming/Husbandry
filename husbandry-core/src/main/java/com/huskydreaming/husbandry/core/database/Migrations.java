package com.huskydreaming.husbandry.core.database;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;

/**
 * Brings Husbandry's tables up to date, on every kind of database.
 *
 * <p>Each schema version is one SQL file for each migration folder, at
 * {@code husbandry/migration/<folder>/V<version>__<name>.sql}, with {@code {prefix}} where the table prefix goes.
 * Statements end with {@code ;}, and lines starting with {@code --} are comments. The {@value #HISTORY} table records
 * which versions have run, so each runs once.
 *
 * <p>To change the schema, add a name to the end of {@link #VERSIONS} and a file for it in every folder. Never edit a
 * version that has shipped: servers that already ran it won't run it again.
 *
 * <p>Servers sharing a database may start at the same moment, so MySQL, MariaDB and PostgreSQL run the versions while
 * holding a lock that only one server can hold at a time.
 */
@UtilityClass
class Migrations {

    /** Every schema version, oldest first. The first is version 1. */
    static final List<String> VERSIONS = List.of("create_studbook", "add_sex");

    static final String HISTORY = "schema_history";

    private static final String LOCK = "schema_lock";
    private static final int LOCK_TIMEOUT_SECONDS = 60;

    static void apply(Database database) {
        database.execute(connection -> {
            lock(database, connection);
            try {
                try (var statement = connection.createStatement()) {
                    statement.execute("CREATE TABLE IF NOT EXISTS " + database.table(HISTORY) + " ("
                            + "version INTEGER NOT NULL PRIMARY KEY, "
                            + "name VARCHAR(100) NOT NULL, "
                            + "installed_at BIGINT NOT NULL)");
                }
                int current = currentVersion(database, connection);
                if (current > VERSIONS.size()) {
                    throw new DataAccessException("This database was updated by a newer version of Husbandry (schema "
                            + current + "), but this version only knows up to schema " + VERSIONS.size()
                            + ". Update Husbandry on this server too.");
                }
                for (int version = current + 1; version <= VERSIONS.size(); version++) {
                    run(database, connection, version);
                }
            } finally {
                unlock(database, connection);
            }
        });
    }

    /** Where a version's SQL file is, for one kind of database. */
    static String resource(DatabaseType type, int version) {
        return "/husbandry/migration/%s/V%d__%s.sql".formatted(type.migrationFolder(), version, VERSIONS.get(version - 1));
    }

    /** Splits a migration file into statements, and fills in the table prefix. */
    static List<String> statements(String script, String tablePrefix) {
        var withoutComments = script.lines()
                .filter(line -> !line.strip().startsWith("--"))
                .collect(Collectors.joining("\n"));
        return Arrays.stream(withoutComments.split(";"))
                .map(String::strip)
                .filter(statement -> !statement.isEmpty())
                .map(statement -> statement.replace("{prefix}", tablePrefix))
                .toList();
    }

    private static void run(Database database, Connection connection, int version) throws SQLException {
        var statements = statements(read(resource(database.type(), version)), database.tablePrefix());
        // On MySQL and MariaDB each table change is saved at once, so a failure part way can't be undone. Keep each
        // version small for them.
        boolean rollsBack = database.type().rollsBackSchemaChanges();
        connection.setAutoCommit(!rollsBack);
        try {
            try (var statement = connection.createStatement()) {
                for (var sql : statements) {
                    statement.execute(sql);
                }
            }
            try (var record = connection.prepareStatement(
                    "INSERT INTO " + database.table(HISTORY) + " (version, name, installed_at) VALUES (?, ?, ?)")) {
                record.setInt(1, version);
                record.setString(2, VERSIONS.get(version - 1));
                record.setLong(3, Instant.now().toEpochMilli());
                record.executeUpdate();
            }
            if (rollsBack) {
                connection.commit();
            }
        } catch (SQLException | RuntimeException exception) {
            if (rollsBack) {
                connection.rollback();
            }
            throw new DataAccessException("Couldn't update the database to schema " + version + " ("
                    + VERSIONS.get(version - 1) + "): " + exception.getMessage(), exception);
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private static int currentVersion(Database database, Connection connection) throws SQLException {
        try (var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT MAX(version) FROM " + database.table(HISTORY))) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    private static void lock(Database database, Connection connection) throws SQLException {
        var name = database.table(LOCK);
        switch (database.type()) {
            case SQLITE -> { }
            case MYSQL, MARIADB -> {
                try (var statement = connection.prepareStatement("SELECT GET_LOCK(?, ?)")) {
                    statement.setString(1, name);
                    statement.setInt(2, LOCK_TIMEOUT_SECONDS);
                    try (var result = statement.executeQuery()) {
                        if (!result.next() || result.getInt(1) != 1) {
                            throw new DataAccessException("Another server has been updating the database for over "
                                    + LOCK_TIMEOUT_SECONDS + " seconds. Try again once it has started.");
                        }
                    }
                }
            }
            case POSTGRESQL -> {
                try (var statement = connection.prepareStatement("SELECT pg_advisory_lock(?)")) {
                    statement.setLong(1, name.hashCode());
                    statement.execute();
                }
            }
        }
    }

    private static void unlock(Database database, Connection connection) throws SQLException {
        var name = database.table(LOCK);
        var sql = switch (database.type()) {
            case SQLITE -> null;
            case MYSQL, MARIADB -> "SELECT RELEASE_LOCK(?)";
            case POSTGRESQL -> "SELECT pg_advisory_unlock(?)";
        };
        if (sql == null) {
            return;
        }
        try (var statement = connection.prepareStatement(sql)) {
            if (database.type() == DatabaseType.POSTGRESQL) {
                statement.setLong(1, name.hashCode());
            } else {
                statement.setString(1, name);
            }
            statement.execute();
        }
    }

    private static String read(String resource) {
        try (var stream = Migrations.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("Husbandry's jar is missing the migration " + resource);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
