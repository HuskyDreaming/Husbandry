package com.huskydreaming.husbandry.core.service.livestock;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Origin;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.TestCores;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class LivestockServiceTest {

    private final com.huskydreaming.husbandry.core.HusbandryCore core = TestCores.inMemory();
    private final LivestockService livestock = core.livestock();
    private final MemoryHolder sheep = new MemoryHolder(UUID.randomUUID());

    @AfterEach
    void close() {
        core.close();
    }

    @Test
    void anAnimalSeenForTheFirstTimeBecomesAFounder() {
        var founder = livestock.track(sheep).orElseThrow();

        assertThat(founder.id()).isEqualTo(sheep.id());
        assertThat(founder.species()).isEqualTo("sheep");
        assertThat(founder.origin()).isEqualTo(Origin.FOUNDER);
        assertThat(founder.generation()).isZero();
        assertThat(founder.bornAt()).isEqualTo(Samples.BORN);
        assertThat(founder.genome().traits()).containsOnlyKeys(Trait.SIZE, Trait.YIELD, Trait.FERTILITY);
        assertThat(livestock.find(sheep)).contains(founder);
        assertThat(core.studbook().find(sheep.id()).join()).contains(StudbookEntry.of(founder));
    }

    @Test
    void anAnimalKeepsItsGenes() {
        assertThat(livestock.track(sheep)).isEqualTo(livestock.track(sheep));
    }

    @Test
    void speciesHusbandryDoesntKeepAreLeftAlone() {
        var zombie = new MemoryHolder(UUID.randomUUID(), "zombie");

        assertThat(livestock.keeps(zombie)).isFalse();
        assertThat(livestock.track(zombie)).isEmpty();
        livestock.recordName(zombie, "Zed");
        livestock.recordDeath(zombie, DeathCause.PLAYER);

        assertThat(zombie.trees()).isEmpty();
        assertThat(core.studbook().find(zombie.id()).join()).isEmpty();
    }

    @Test
    void aDeathIsRecordedWithTheNameAndCause() {
        var founder = livestock.track(sheep).orElseThrow();

        sheep.name(" Daisy ");
        livestock.recordDeath(sheep, DeathCause.PLAYER);

        assertThat(core.studbook().find(sheep.id()).join())
                .contains(new StudbookEntry(founder, "Daisy", new DeadStatus(Samples.BORN, DeathCause.PLAYER)));
    }

    @Test
    void aBlankNameCountsAsNoName() {
        livestock.track(sheep);

        sheep.name("   ");
        livestock.recordDeath(sheep, DeathCause.MOB);

        assertThat(core.studbook().find(sheep.id()).join())
                .hasValueSatisfying(entry -> assertThat(entry.name()).isNull());
    }

    @Test
    void theDeathOfAnAnimalHusbandryNeverTrackedIsNotRecorded() {
        livestock.recordDeath(sheep, DeathCause.MOB);

        assertThat(core.studbook().find(sheep.id()).join()).isEmpty();
    }

    @Test
    void aNewAnimalIsAddedToTheStudbookWithItsName() {
        sheep.name("Bramble");

        livestock.track(sheep);

        assertThat(core.studbook().find(sheep.id()).join())
                .hasValueSatisfying(entry -> assertThat(entry.name()).isEqualTo("Bramble"));
    }

    @Test
    void aNewNameIsRecorded() {
        livestock.track(sheep);

        livestock.recordName(sheep, " Bramble ");

        assertThat(core.studbook().find(sheep.id()).join())
                .hasValueSatisfying(entry -> assertThat(entry.name()).isEqualTo("Bramble"));
    }

    @Test
    void namingAnAnimalHusbandryNeverTrackedRecordsNothing() {
        livestock.recordName(sheep, "Bramble");

        assertThat(sheep.trees()).isEmpty();
        assertThat(core.studbook().find(sheep.id()).join()).isEmpty();
    }
}
