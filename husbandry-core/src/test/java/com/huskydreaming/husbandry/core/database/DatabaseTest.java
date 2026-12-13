package com.huskydreaming.husbandry.core.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseTest {

    @TempDir
    Path folder;

    @Test
    void makesTheFoldersForASqliteFile() {
        var settings = DatabaseSettings.DEFAULT.withFile("data/studbook.db");

        try (var _ = Database.connect(settings, folder)) {
            assertThat(folder.resolve("data/studbook.db")).exists();
        }
    }

    @Test
    void writesASqliteFileThroughItsWriteAheadLog() {
        try (var database = Database.connect(DatabaseSettings.DEFAULT, folder)) {
            var journalMode = database.query(connection -> {
                try (var statement = connection.createStatement();
                     var result = statement.executeQuery("PRAGMA journal_mode")) {
                    result.next();
                    return result.getString(1);
                }
            });

            assertThat(journalMode).isEqualToIgnoringCase("wal");
        }
    }

    @Test
    void namesTheTablesWithThePrefix() {
        try (var database = Database.inMemory()) {
            assertThat(database.table("studbook")).isEqualTo("husbandry_studbook");
        }
    }

    @Test
    void saysWhereItCouldNotConnect() {
        // Nothing listens on port 1, so the connection is refused at once.
        var settings = DatabaseSettings.DEFAULT
                .withType(DatabaseType.MARIADB)
                .withHost("127.0.0.1")
                .withPort(1)
                .withPassword("secret")
                .withPool(PoolSettings.DEFAULT.withConnectionTimeout(Duration.ofMillis(500)));

        assertThatThrownBy(() -> Database.connect(settings, folder))
                .isInstanceOf(DataAccessException.class)
                .hasMessageStartingWith("Couldn't connect to the MariaDB database 'husbandry' at 127.0.0.1:1")
                .message().doesNotContain("secret");
    }
}
