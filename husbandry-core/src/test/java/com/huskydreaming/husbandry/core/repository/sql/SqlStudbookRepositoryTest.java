package com.huskydreaming.husbandry.core.repository.sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.database.DataAccessException;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.core.database.DatabaseType;
import com.huskydreaming.husbandry.core.database.TestDatabases;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.slf4j.helpers.NOPLogger;

/** Runs on every kind of database. MySQL, MariaDB and PostgreSQL need Docker; without it they are skipped. */
class SqlStudbookRepositoryTest {

    private static final DeadStatus DIED = new DeadStatus(Samples.BORN.plusSeconds(86_400), DeathCause.PLAYER);

    private final SafeDecoder decoder = new SafeDecoder(NOPLogger.NOP_LOGGER);
    private final List<Database> opened = new ArrayList<>();

    @TempDir
    Path folder;

    @AfterEach
    void closeDatabases() {
        opened.forEach(Database::close);
    }

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void findsWhatWasSaved(DatabaseType type) {
        var studbook = studbook(connect(TestDatabases.settings(type, folder)));
        var bramble = StudbookEntry.of(Samples.bramble()).withName("Bramble");

        studbook.save(bramble);

        assertThat(studbook.find(Samples.BRAMBLE)).contains(bramble);
    }

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void aParentThatDiedIsStillInTheStudbook(DatabaseType type) {
        var studbook = studbook(connect(TestDatabases.settings(type, folder)));
        studbook.save(StudbookEntry.of(Samples.daisy()).withName("Daisy"));
        studbook.save(StudbookEntry.of(Samples.bramble()));

        studbook.save(StudbookEntry.of(Samples.daisy()).withName("Daisy").withStatus(DIED));

        assertThat(studbook.findAll(List.of(Samples.DAISY, Samples.OLD_TOM))).singleElement().satisfies(daisy -> {
            assertThat(daisy.name()).isEqualTo("Daisy");
            assertThat(daisy.status()).isEqualTo(DIED);
        });
    }

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void findsAnAnimalsChildren(DatabaseType type) {
        var studbook = studbook(connect(TestDatabases.settings(type, folder)));
        studbook.save(StudbookEntry.of(Samples.daisy()));
        studbook.save(StudbookEntry.of(Samples.bramble()));

        assertThat(studbook.findChildren(Samples.DAISY)).extracting(StudbookEntry::id).containsExactly(Samples.BRAMBLE);
        assertThat(studbook.findChildren(Samples.BRAMBLE)).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void savingAgainReplacesTheEntry(DatabaseType type) {
        var database = connect(TestDatabases.settings(type, folder));
        var studbook = studbook(database);

        studbook.save(StudbookEntry.of(Samples.daisy()));
        studbook.save(StudbookEntry.of(Samples.daisy()).withStatus(DIED));

        assertThat(countRows(database)).isEqualTo(1);
        assertThat(studbook.find(Samples.DAISY)).hasValueSatisfying(daisy -> assertThat(daisy.isAlive()).isFalse());
    }

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void skipsADamagedRowInsteadOfFailing(DatabaseType type) {
        var database = connect(TestDatabases.settings(type, folder));
        var studbook = studbook(database);
        studbook.save(StudbookEntry.of(Samples.daisy()));
        database.execute(connection -> {
            try (var statement = connection.createStatement()) {
                statement.execute("INSERT INTO " + database.table(StudbookRow.TABLE)
                        + " (id, species, generation, born_at, genome)"
                        + " VALUES ('not-a-uuid', 'sheep', 0, 0, 'size=9/9')");
            }
        });

        assertThat(studbook.findChildren(Samples.GRANDMOTHER)).extracting(StudbookEntry::id)
                .containsExactly(Samples.DAISY);
        assertThat(countRows(database)).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void anAnimalRecordedBeforeSexesGetsTheSexItsRowSays(DatabaseType type) {
        var database = connect(TestDatabases.settings(type, folder));
        var studbook = studbook(database);
        var oldTom = "00000000-0000-4000-8000-000000000003";
        database.execute(connection -> {
            try (var statement = connection.createStatement()) {
                statement.execute("INSERT INTO " + database.table(StudbookRow.TABLE)
                        + " (id, species, generation, born_at, genome)"
                        + " VALUES ('" + oldTom + "', 'sheep', 0, 0, 'size=3/3')");
            }
        });

        assertThat(studbook.find(UUID.fromString(oldTom)))
                .hasValueSatisfying(entry -> assertThat(entry.animal().sex()).isEqualTo(Sex.MALE));
    }

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void keepsItsDataWhenTheServerRestarts(DatabaseType type) {
        var settings = TestDatabases.settings(type, folder);
        try (var first = Database.connect(settings, folder)) {
            studbook(first).save(StudbookEntry.of(Samples.daisy()).withStatus(DIED));
        }

        try (var second = Database.connect(settings, folder)) {
            assertThat(studbook(second).find(Samples.DAISY))
                    .hasValueSatisfying(daisy -> assertThat(daisy.status()).isEqualTo(DIED));
        }
    }

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void refusesADatabaseThatANewerVersionUpdated(DatabaseType type) {
        var settings = TestDatabases.settings(type, folder);
        try (var database = Database.connect(settings, folder)) {
            database.execute(connection -> {
                try (var statement = connection.createStatement()) {
                    statement.execute("INSERT INTO " + database.table("schema_history")
                            + " (version, name, installed_at) VALUES (99, 'from_the_future', 0)");
                }
            });
        }

        assertThatThrownBy(() -> Database.connect(settings, folder))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("newer version");
    }

    private Database connect(DatabaseSettings settings) {
        var database = Database.connect(settings, folder);
        opened.add(database);
        return database;
    }

    private SqlStudbookRepository studbook(Database database) {
        return new SqlStudbookRepository(database, decoder);
    }

    private static int countRows(Database database) {
        return database.query(connection -> {
            try (var statement = connection.createStatement();
                 var result = statement.executeQuery("SELECT COUNT(*) FROM " + database.table(StudbookRow.TABLE))) {
                result.next();
                return result.getInt(1);
            }
        });
    }
}
