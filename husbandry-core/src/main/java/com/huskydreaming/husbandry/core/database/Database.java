package com.huskydreaming.husbandry.core.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Map;

/**
 * Husbandry's database: SQLite, MySQL, MariaDB or PostgreSQL, through a HikariCP connection pool.
 *
 * <p>Connecting brings its tables up to date. Every call blocks while the database works, so never make one on the
 * server's main thread.
 */
public final class Database implements AutoCloseable {

    private static final String POOL_NAME = "Husbandry";

    /** Well-known MySQL driver settings that cache prepared statements, so repeated queries are parsed once. */
    private static final Map<String, String> MYSQL_PROPERTIES = Map.of(
            "cachePrepStmts", "true",
            "prepStmtCacheSize", "250",
            "prepStmtCacheSqlLimit", "2048",
            "useServerPrepStmts", "true");

    private final HikariDataSource dataSource;
    private final DatabaseType type;
    private final String tablePrefix;

    private Database(HikariDataSource dataSource, DatabaseType type, String tablePrefix) {
        this.dataSource = dataSource;
        this.type = type;
        this.tablePrefix = tablePrefix;
    }

    /**
     * Connects, then brings the tables up to date.
     *
     * @param dataFolder the plugin's folder, where a SQLite file is kept
     * @throws DataAccessException if it can't connect, or the tables were updated by a newer version of Husbandry
     */
    public static Database connect(DatabaseSettings settings, Path dataFolder) {
        var type = settings.type();
        var config = newConfig(type);
        config.setConnectionTimeout(settings.pool().connectionTimeout().toMillis());
        config.setMaxLifetime(settings.pool().maxLifetime().toMillis());
        String where;
        if (type == DatabaseType.SQLITE) {
            var file = sqliteFile(settings, dataFolder);
            config.setJdbcUrl("jdbc:sqlite:" + file);
            useOneSqliteConnection(config);
            where = "the SQLite database at " + file;
        } else {
            var address = settings.host() + ":" + settings.portOrDefault();
            config.setJdbcUrl("jdbc:" + type.id() + "://" + address + "/" + settings.database());
            config.setUsername(settings.username());
            config.setPassword(settings.password());
            config.setMaximumPoolSize(settings.pool().maximumSize());
            config.setMinimumIdle(settings.pool().minimumIdle());
            if (type == DatabaseType.MYSQL) {
                MYSQL_PROPERTIES.forEach(config::addDataSourceProperty);
            }
            where = "the " + type.displayName() + " database '" + settings.database() + "' at " + address;
        }
        settings.properties().forEach(config::addDataSourceProperty);
        return open(config, type, settings.tablePrefix(), where);
    }

    /** A SQLite database that lives in memory and is gone once closed. For tests. */
    public static Database inMemory() {
        var config = newConfig(DatabaseType.SQLITE);
        config.setJdbcUrl("jdbc:sqlite::memory:");
        useOneSqliteConnection(config);
        // The database only exists while its connection is open, so the pool must never replace it.
        config.setMaxLifetime(0);
        config.setIdleTimeout(0);
        return open(config, DatabaseType.SQLITE, DatabaseSettings.DEFAULT.tablePrefix(), "an in-memory database");
    }

    public DatabaseType type() {
        return type;
    }

    /** The full name of one of Husbandry's tables, with the configured prefix, such as {@code husbandry_studbook}. */
    public String table(String name) {
        return tablePrefix + name;
    }

    String tablePrefix() {
        return tablePrefix;
    }

    /** Runs the work with a connection from the pool. */
    public <T> T query(SqlWork<T> work) {
        try (var connection = dataSource.getConnection()) {
            return work.run(connection);
        } catch (SQLException exception) {
            throw new DataAccessException(exception.getMessage(), exception);
        }
    }

    public void execute(SqlAction action) {
        query(connection -> {
            action.run(connection);
            return null;
        });
    }

    /** Runs the action in a transaction: either all of its changes are saved, or none are. */
    public void transaction(SqlAction action) {
        execute(connection -> {
            connection.setAutoCommit(false);
            try {
                action.run(connection);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        });
    }

    /** Closes every connection in the pool. */
    @Override
    public void close() {
        dataSource.close();
    }

    private static HikariConfig newConfig(DatabaseType type) {
        var config = new HikariConfig();
        config.setPoolName(POOL_NAME);
        try {
            config.setDriverClassName(type.driverClass());
        } catch (RuntimeException exception) {
            throw new DataAccessException("The " + type.displayName() + " driver (" + type.driverClass()
                    + ") isn't installed", exception);
        }
        return config;
    }

    /** SQLite lets one connection write at a time, so the pool keeps exactly one. */
    private static void useOneSqliteConnection(HikariConfig config) {
        config.setMaximumPoolSize(1);
        config.setMinimumIdle(1);
        config.addDataSourceProperty("journal_mode", "WAL");
        config.addDataSourceProperty("busy_timeout", "10000");
    }

    private static Path sqliteFile(DatabaseSettings settings, Path dataFolder) {
        var file = dataFolder.resolve(settings.file()).toAbsolutePath();
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException exception) {
            throw new DataAccessException("Couldn't create the folder for " + file, exception);
        }
        return file;
    }

    private static Database open(HikariConfig config, DatabaseType type, String tablePrefix, String where) {
        HikariDataSource dataSource;
        try {
            dataSource = new HikariDataSource(config);
        } catch (RuntimeException exception) {
            throw new DataAccessException("Couldn't connect to " + where + ": " + rootMessage(exception), exception);
        }
        var database = new Database(dataSource, type, tablePrefix);
        try {
            Migrations.apply(database);
        } catch (RuntimeException exception) {
            database.close();
            throw exception;
        }
        return database;
    }

    /** The message of the deepest cause, which names the real problem, such as a refused connection. */
    private static String rootMessage(Throwable exception) {
        var message = exception.getMessage();
        for (var cause = exception.getCause(); cause != null; cause = cause.getCause()) {
            if (cause.getMessage() != null) {
                message = cause.getMessage();
            }
        }
        return message;
    }
}
