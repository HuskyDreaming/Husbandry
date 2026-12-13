package com.huskydreaming.husbandry.core.repository.sql;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.locks.ReentrantLock;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

/**
 * Husbandry's SQLite database.
 *
 * <p>SQLite allows one writer at a time, so this keeps a single connection and runs one piece of work on it at a time.
 * Every call blocks while the database works: never make them on the server's main thread.
 */
public final class Database implements AutoCloseable {

    private final Connection connection;
    private final ReentrantLock lock = new ReentrantLock();

    private Database(Connection connection) {
        this.connection = connection;
    }

    /** Opens the database in this file, creating it if needed and bringing its tables up to date. */
    public static Database open(Path file) {
        var absolute = file.toAbsolutePath();
        try {
            Files.createDirectories(absolute.getParent());
        } catch (IOException exception) {
            throw new DataAccessException("Couldn't create the folder for " + absolute, exception);
        }
        return connect("jdbc:sqlite:" + absolute);
    }

    /** Opens a database that only lives in memory and is gone once closed. Useful for tests. */
    public static Database inMemory() {
        return connect("jdbc:sqlite::memory:");
    }

    private static Database connect(String url) {
        var config = new SQLiteConfig();
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        var dataSource = new SQLiteDataSource(config);
        dataSource.setUrl(url);

        Database database;
        try {
            database = new Database(dataSource.getConnection());
        } catch (SQLException exception) {
            throw new DataAccessException("Couldn't open the database at " + url, exception);
        }
        try {
            Migrations.apply(database);
        } catch (RuntimeException exception) {
            database.close();
            throw exception;
        }
        return database;
    }

    public <T> T query(SqlWork<T> work) {
        lock.lock();
        try {
            return work.run(connection);
        } catch (SQLException exception) {
            throw new DataAccessException(exception.getMessage(), exception);
        } finally {
            lock.unlock();
        }
    }

    public void execute(SqlAction action) {
        lock.lock();
        try {
            action.run(connection);
        } catch (SQLException exception) {
            throw new DataAccessException(exception.getMessage(), exception);
        } finally {
            lock.unlock();
        }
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

    @Override
    public void close() {
        lock.lock();
        try {
            connection.close();
        } catch (SQLException exception) {
            throw new DataAccessException("Couldn't close the database", exception);
        } finally {
            lock.unlock();
        }
    }
}
