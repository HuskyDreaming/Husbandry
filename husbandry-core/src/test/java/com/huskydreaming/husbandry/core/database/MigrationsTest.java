package com.huskydreaming.husbandry.core.database;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MigrationsTest {

    @TempDir
    Path folder;

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void runsEachVersionOnce(DatabaseType type) {
        var settings = TestDatabases.settings(type, folder);
        Database.connect(settings, folder).close();

        try (var database = Database.connect(settings, folder)) {
            assertThat(versions(database)).containsExactly(1, 2);
        }
    }

    @ParameterizedTest
    @EnumSource(value = DatabaseType.class, names = {"MYSQL", "MARIADB", "POSTGRESQL"})
    void serversStartingAtTheSameMomentUpdateTheDatabaseOnce(DatabaseType type) throws Exception {
        var settings = TestDatabases.settings(type, folder);

        try (var servers = Executors.newFixedThreadPool(4)) {
            var starts = IntStream.range(0, 4)
                    .mapToObj(_ -> servers.submit(() -> Database.connect(settings, folder)))
                    .toList();
            for (var start : starts) {
                start.get(2, TimeUnit.MINUTES).close();
            }
        }

        try (var database = Database.connect(settings, folder)) {
            assertThat(versions(database)).containsExactly(1, 2);
        }
    }

    @Test
    void everyKindOfDatabaseHasAFileForEveryVersion() {
        for (var type : DatabaseType.values()) {
            for (int version = 1; version <= Migrations.VERSIONS.size(); version++) {
                assertThat(Migrations.class.getResource(Migrations.resource(type, version)))
                        .as("%s schema %d", type, version)
                        .isNotNull();
            }
        }
    }

    @Test
    void splitsAFileIntoStatementsAndFillsInThePrefix() {
        var script = """
                -- A comment; even with a semicolon.
                CREATE TABLE {prefix}animals (id INT);

                CREATE INDEX {prefix}animals_id ON {prefix}animals (id);
                """;

        assertThat(Migrations.statements(script, "farm_")).containsExactly(
                "CREATE TABLE farm_animals (id INT)",
                "CREATE INDEX farm_animals_id ON farm_animals (id)");
    }

    private static List<Integer> versions(Database database) {
        return database.query(connection -> {
            try (var statement = connection.createStatement();
                 var result = statement.executeQuery(
                         "SELECT version FROM " + database.table(Migrations.HISTORY) + " ORDER BY version")) {
                var versions = new ArrayList<Integer>();
                while (result.next()) {
                    versions.add(result.getInt(1));
                }
                return versions;
            }
        });
    }
}
