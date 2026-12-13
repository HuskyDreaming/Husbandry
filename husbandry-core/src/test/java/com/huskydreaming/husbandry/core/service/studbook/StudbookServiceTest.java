package com.huskydreaming.husbandry.core.service.studbook;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.core.repository.sql.SqlStudbookRepository;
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
    private final SqlStudbookRepository repository =
            new SqlStudbookRepository(database, new SafeDecoder(NOPLogger.NOP_LOGGER));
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

        studbook.register(lostItsData, null).join();

        assertThat(studbook.find(Samples.BRAMBLE).join()).hasValueSatisfying(bramble -> {
            assertThat(bramble.animal()).isEqualTo(Samples.bramble());
            assertThat(bramble.name()).isEqualTo("Bramble");
        });
    }

    @Test
    void aReadSeesEveryWriteAskedForBeforeIt() {
        studbook.register(Samples.daisy(), null);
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
    void registeringKeepsTheNameTag() {
        studbook.register(Samples.daisy(), "Daisy").join();

        assertThat(repository.find(Samples.DAISY)).contains(StudbookEntry.of(Samples.daisy()).withName("Daisy"));
    }

    @Test
    void aLivingAnimalsNameIsKeptUpToDate() {
        studbook.register(Samples.daisy(), "Daisy");
        studbook.recordName(Samples.daisy(), "Dolly");

        assertThat(studbook.find(Samples.DAISY).join()).contains(StudbookEntry.of(Samples.daisy()).withName("Dolly"));
    }

    @Test
    void aNamedAnimalMissingFromTheStudbookIsAdded() {
        studbook.recordName(Samples.bramble(), "Bramble").join();

        assertThat(repository.find(Samples.BRAMBLE)).contains(StudbookEntry.of(Samples.bramble()).withName("Bramble"));
    }

    @Test
    void anUnnamedAnimalMissingFromTheStudbookIsNotAdded() {
        studbook.recordName(Samples.bramble(), null).join();

        assertThat(repository.find(Samples.BRAMBLE)).isEmpty();
    }

    @Test
    void anUnnamedFounderMissingFromTheStudbookLeavesNothingWhenItDies() {
        studbook.recordDeath(Samples.founder(Samples.OLD_TOM), null, DIED).join();

        assertThat(repository.find(Samples.OLD_TOM)).isEmpty();
    }

    @Test
    void aNamedFounderMissingFromTheStudbookIsRecordedWhenItDies() {
        studbook.recordDeath(Samples.founder(Samples.OLD_TOM), "Old Tom", DIED).join();

        assertThat(repository.find(Samples.OLD_TOM))
                .contains(new StudbookEntry(Samples.founder(Samples.OLD_TOM), "Old Tom", DIED));
    }

    @Test
    void aDeadAnimalKeepsTheNameItDiedWith() {
        repository.save(StudbookEntry.of(Samples.daisy()).withName("Daisy").withStatus(DIED));

        studbook.recordName(Samples.daisy(), "Dolly").join();

        assertThat(repository.find(Samples.DAISY)).hasValueSatisfying(
                daisy -> assertThat(daisy.name()).isEqualTo("Daisy"));
    }

    @Test
    void findsChildren() {
        studbook.register(Samples.daisy(), null);
        studbook.register(Samples.bramble(), null);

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
            studbook.register(founder, null);
        }
        return ids;
    }
}
