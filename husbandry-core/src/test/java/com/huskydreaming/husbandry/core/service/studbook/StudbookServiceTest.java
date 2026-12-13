package com.huskydreaming.husbandry.core.service.studbook;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.repository.sql.Database;
import com.huskydreaming.husbandry.core.repository.sql.SqliteStudbookRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

class StudbookServiceTest {

    private static final DeadStatus DIED = new DeadStatus(Samples.BORN.plusSeconds(86_400), DeathCause.MOB);

    private final Database database = Database.inMemory();
    private final SqliteStudbookRepository repository =
            new SqliteStudbookRepository(database, new SafeDecoder(NOPLogger.NOP_LOGGER));
    private final StudbookService studbook =
            new StudbookService(repository, ForkJoinPool.commonPool(), NOPLogger.NOP_LOGGER);

    @AfterEach
    void close() {
        studbook.close();
        database.close();
    }

    @Test
    void registeringNeverOverwritesTheHistoryTheStudbookHas() {
        repository.save(StudbookEntry.of(Samples.bramble()).withName("Bramble"));
        var lostItsData = Samples.founder(Samples.BRAMBLE);

        studbook.register(lostItsData).join();

        assertThat(studbook.find(Samples.BRAMBLE).join()).hasValueSatisfying(bramble -> {
            assertThat(bramble.animal()).isEqualTo(Samples.bramble());
            assertThat(bramble.name()).isEqualTo("Bramble");
        });
    }

    @Test
    void aReadSeesEveryWriteAskedForBeforeIt() {
        studbook.register(Samples.daisy());
        studbook.recordDeath(Samples.daisy(), "Daisy", DIED);

        assertThat(studbook.find(Samples.DAISY).join()).contains(new StudbookEntry(Samples.daisy(), "Daisy", DIED));
    }

    @Test
    void aDeathWithNoNameKeepsTheNameItHad() {
        repository.save(StudbookEntry.of(Samples.daisy()).withName("Daisy"));

        studbook.recordDeath(Samples.daisy(), null, DIED).join();

        assertThat(repository.find(Samples.DAISY)).hasValueSatisfying(daisy -> {
            assertThat(daisy.name()).isEqualTo("Daisy");
            assertThat(daisy.status()).isEqualTo(DIED);
        });
    }

    @Test
    void anAnimalMissingFromTheStudbookIsAddedWhenItDies() {
        studbook.recordDeath(Samples.bramble(), null, DIED).join();

        assertThat(repository.find(Samples.BRAMBLE)).contains(StudbookEntry.of(Samples.bramble()).withStatus(DIED));
    }

    @Test
    void findsChildren() {
        studbook.register(Samples.daisy());
        studbook.register(Samples.bramble());

        assertThat(studbook.findChildren(Samples.DAISY).join())
                .extracting(StudbookEntry::id)
                .containsExactly(Samples.BRAMBLE);
    }

    @Test
    void closingFinishesTheWorkAlreadyAskedFor() {
        var ids = registerFounders(studbook, 50);

        studbook.close();

        assertThat(repository.findAll(ids)).hasSize(50);
    }

    @Test
    void closingFinishesTheWorkEvenIfTheSchedulerHasStopped() {
        Executor stoppedScheduler = _ -> { };
        var stopping = new StudbookService(repository, stoppedScheduler, NOPLogger.NOP_LOGGER);
        var ids = registerFounders(stopping, 5);

        stopping.close();

        assertThat(repository.findAll(ids)).hasSize(5);
    }

    private static List<UUID> registerFounders(StudbookService studbook, int count) {
        var ids = new ArrayList<UUID>();
        for (int index = 0; index < count; index++) {
            var founder = Samples.founder(UUID.randomUUID());
            ids.add(founder.id());
            studbook.register(founder);
        }
        return ids;
    }
}
