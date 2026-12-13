package com.huskydreaming.husbandry.core.repository.sql;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import lombok.experimental.UtilityClass;

/**
 * Brings the database's tables up to date. Each schema version's statements run once, in order, in a transaction.
 * SQLite's {@code user_version} records how many versions have run.
 *
 * <p>To change the schema, add a new version to the end of {@link #VERSIONS}. Never edit one that has shipped.
 */
@UtilityClass
class Migrations {

    private static final List<List<String>> VERSIONS = List.of(
            List.of(
                    """
                    CREATE TABLE studbook (
                        id           TEXT    PRIMARY KEY,
                        species      TEXT    NOT NULL,
                        name         TEXT,
                        generation   INTEGER NOT NULL,
                        born_at      INTEGER NOT NULL,
                        mother_id    TEXT,
                        father_id    TEXT,
                        grandparents TEXT    NOT NULL DEFAULT '',
                        genome       TEXT    NOT NULL,
                        died_at      INTEGER,
                        death_cause  TEXT,
                        CHECK ((mother_id IS NULL) = (father_id IS NULL)),
                        CHECK ((died_at IS NULL) = (death_cause IS NULL))
                    )""",
                    "CREATE INDEX studbook_mother ON studbook (mother_id)",
                    "CREATE INDEX studbook_father ON studbook (father_id)"));

    static void apply(Database database) {
        int current = database.query(Migrations::userVersion);
        if (current > VERSIONS.size()) {
            throw new DataAccessException("The database was made by a newer version of Husbandry (schema " + current
                    + "), but this version only knows up to schema " + VERSIONS.size());
        }
        for (int version = current; version < VERSIONS.size(); version++) {
            var statements = VERSIONS.get(version);
            int next = version + 1;
            database.transaction(connection -> {
                try (var statement = connection.createStatement()) {
                    for (var sql : statements) {
                        statement.execute(sql);
                    }
                    statement.execute("PRAGMA user_version = " + next);
                }
            });
        }
    }

    private static int userVersion(Connection connection) throws SQLException {
        try (var statement = connection.createStatement();
             var result = statement.executeQuery("PRAGMA user_version")) {
            return result.next() ? result.getInt(1) : 0;
        }
    }
}
