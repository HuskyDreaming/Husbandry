package com.huskydreaming.husbandry.core.service.breeding;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.api.model.livestock.Origin;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.TestCores;
import com.huskydreaming.husbandry.core.genetics.GeneticsRules;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class BreedingServiceTest {

    private HusbandryCore core = TestCores.inMemory();

    @AfterEach
    void close() {
        core.close();
    }

    @Test
    void youngGetTheirFamilyAndGenesFromBothParents() {
        var breeding = breeding(TestCores.NO_CHANCE);
        var daisy = tracked(Samples.daisy());
        var oldTom = tracked(Samples.founder(Samples.OLD_TOM));
        var lamb = new MemoryHolder(UUID.randomUUID());

        var young = breeding.breed(daisy, oldTom, lamb).orElseThrow();

        assertThat(young.id()).isEqualTo(lamb.id());
        assertThat(young.origin()).isEqualTo(
                new BredOrigin(Samples.DAISY, Samples.OLD_TOM, Set.of(Samples.GRANDMOTHER, Samples.GRANDFATHER)));
        assertThat(young.generation()).isEqualTo(2);
        assertThat(young.bornAt()).isEqualTo(Samples.BORN);
        assertThat(young.genome().gene(Trait.FERTILITY)).contains(GenePair.of(5, 5));
        assertThat(core.livestock().find(lamb)).contains(young);
        assertThat(core.studbook().findChildren(Samples.DAISY).join())
                .extracting(StudbookEntry::animal)
                .containsExactly(young);
    }

    @Test
    void parentsHusbandryHasNotSeenBeforeBecomeFounders() {
        var breeding = breeding(GeneticsRules.DEFAULT);
        var ewe = new MemoryHolder(UUID.randomUUID());
        var ram = new MemoryHolder(UUID.randomUUID());
        var lamb = new MemoryHolder(UUID.randomUUID());

        var young = breeding.breed(ewe, ram, lamb).orElseThrow();

        assertThat(core.livestock().find(ewe)).hasValueSatisfying(
                mother -> assertThat(mother.origin()).isEqualTo(Origin.FOUNDER));
        assertThat(core.livestock().find(ram)).isPresent();
        assertThat(young.generation()).isEqualTo(1);
        assertThat(young.origin().ancestors()).containsExactlyInAnyOrder(ewe.id(), ram.id());
        assertThat(core.studbook().findAll(List.of(ewe.id(), ram.id(), lamb.id())).join()).hasSize(3);
    }

    @Test
    void youngOfSiblingsAreWeaker() {
        var breeding = breeding(TestCores.NO_CHANCE.withCloseKinPenalty(1));
        var sister = tracked(Samples.daisy());
        var brother = tracked(Samples.daisy().toBuilder().id(UUID.randomUUID()).build());

        var young = breeding.breed(sister, brother, new MemoryHolder(UUID.randomUUID())).orElseThrow();

        assertThat(young.genome().gene(Trait.FERTILITY)).contains(GenePair.of(4, 4));
    }

    @Test
    void speciesHusbandryDoesntKeepAreLeftAlone() {
        var breeding = breeding(GeneticsRules.DEFAULT);
        var mare = new MemoryHolder(UUID.randomUUID(), "horse");
        var stallion = new MemoryHolder(UUID.randomUUID(), "horse");
        var foal = new MemoryHolder(UUID.randomUUID(), "horse");

        assertThat(breeding.breed(mare, stallion, foal)).isEmpty();
        assertThat(mare.trees()).isEmpty();
        assertThat(foal.trees()).isEmpty();
    }

    private BreedingService breeding(GeneticsRules rules) {
        core.close();
        core = TestCores.inMemory(TestCores.settings().withGenetics(rules));
        return core.breeding();
    }

    private MemoryHolder tracked(Livestock animal) {
        var holder = new MemoryHolder(animal.id());
        core.livestock().add(holder, animal);
        return holder;
    }
}
