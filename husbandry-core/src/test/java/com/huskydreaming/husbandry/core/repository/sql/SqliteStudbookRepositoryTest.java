package com.huskydreaming.husbandry.core.repository.sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.helpers.NOPLogger;

class SqliteStudbookRepositoryTest {

    private static final DeadStatus DIED = new DeadStatus(Samples.BORN.plusSeconds(86_400), DeathCause.PLAYER);

    private final SafeDecoder decoder = new SafeDecoder(NOPLogger.NOP_LOGGER);
    private final Database database = Database.inMemory();
    private final SqliteStudbookRepository studbook = new SqliteStudbookRepository(database, decoder);

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void findsWhatWasSaved() {
        var bramble = StudbookEntry.of(Samples.bramble()).withName("Bramble");

        studbook.save(bramble);

        assertThat(studbook.find(Samples.BRAMBLE)).contains(bramble);
    }

    @Test
    void aParentThatDiedIsStillInTheStudbook() {
        studbook.save(StudbookEntry.of(Samples.daisy()).withName("Daisy"));
        studbook.save(StudbookEntry.of(Samples.bramble()));

        studbook.save(StudbookEntry.of(Samples.daisy()).withName("Daisy").withStatus(DIED));

        var parents = studbook.findAll(List.of(Samples.DAISY, Samples.OLD_TOM));
        assertThat(parents).singleElement().satisfies(daisy -> {
            assertThat(daisy.name()).isEqualTo("Daisy");
            assertThat(daisy.status()).isEqualTo(DIED);
        });
    }

    @Test
    void findsAnAnimalsChildren() {
        studbook.save(StudbookEntry.of(Samples.daisy()));
        studbook.save(StudbookEntry.of(Samples.bramble()));

        assertThat(studbook.findChildren(Samples.DAISY)).extracting(StudbookEntry::id).containsExactly(Samples.BRAMBLE);
        assertThat(studbook.findChildren(Samples.BRAMBLE)).isEmpty();
    }

    @Test
    void savingAgainReplacesTheEntry() {
        studbook.save(StudbookEntry.of(Samples.daisy()));
        studbook.save(StudbookEntry.of(Samples.daisy()).withStatus(DIED));

        assertThat(countRows()).isEqualTo(1);
        assertThat(studbook.find(Samples.DAISY)).hasValueSatisfying(daisy -> assertThat(daisy.isAlive()).isFalse());
    }

    @Test
    void skipsADamagedRowInsteadOfFailing() {
        studbook.save(StudbookEntry.of(Samples.daisy()));
        database.execute(connection -> {
            try (var statement = connection.createStatement()) {
                statement.execute("""
                        INSERT INTO studbook (id, species, generation, born_at, genome)
                        VALUES ('not-a-uuid', 'sheep', 0, 0, 'size=9/9')""");
            }
        });

        assertThat(studbook.findChildren(Samples.GRANDMOTHER)).extracting(StudbookEntry::id).containsExactly(Samples.DAISY);
        assertThat(studbook.findAll(List.of(Samples.DAISY))).hasSize(1);
        assertThat(countRows()).isEqualTo(2);
    }

    @Test
    void keepsItsDataWhenTheServerRestarts(@TempDir Path folder) {
        var file = folder.resolve("husbandry.db");
        try (var first = Database.open(file)) {
            new SqliteStudbookRepository(first, decoder).save(StudbookEntry.of(Samples.daisy()).withStatus(DIED));
        }

        try (var second = Database.open(file)) {
            assertThat(new SqliteStudbookRepository(second, decoder).find(Samples.DAISY))
                    .hasValueSatisfying(daisy -> assertThat(daisy.status()).isEqualTo(DIED));
        }
    }

    @Test
    void refusesADatabaseFromANewerVersion(@TempDir Path folder) {
        var file = folder.resolve("husbandry.db");
        try (var database = Database.open(file)) {
            database.execute(connection -> {
                try (var statement = connection.createStatement()) {
                    statement.execute("PRAGMA user_version = 99");
                }
            });
        }

        assertThatThrownBy(() -> Database.open(file))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("newer version");
    }

    private int countRows() {
        return database.query(connection -> {
            try (var statement = connection.createStatement();
                 var result = statement.executeQuery("SELECT COUNT(*) FROM studbook")) {
                result.next();
                return result.getInt(1);
            }
        });
    }
}
