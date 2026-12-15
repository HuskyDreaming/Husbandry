package com.huskydreaming.husbandry.core.service.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.api.model.mood.Feeling;
import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.TestCores;
import com.huskydreaming.husbandry.core.repository.holder.HolderMoodRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderSoilRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

class LedgerServiceTest {

    private static final String WHEAT = "wheat";
    private static final String CARROTS = "carrots";
    private static final long NOW = 240_000;

    private final HusbandryCore core = TestCores.inMemory();
    private final LedgerService ledger = core.ledger();

    @AfterEach
    void close() {
        core.close();
    }

    @Test
    void aPageShowsStarsGenerationAndParents() {
        core.studbook().register(Samples.founder(Samples.DAISY), "Daisy");
        core.studbook().register(Samples.founder(Samples.OLD_TOM, Sex.MALE), "Old Tom");
        var bramble = tracked(Samples.bramble()).name("Bramble");

        var page = ledger.read(bramble).join();

        assertThat(page.name()).isEqualTo("Bramble");
        assertThat(page.species()).isEqualTo("sheep");
        assertThat(page.sex()).isEqualTo(Sex.FEMALE);
        assertThat(page.generation()).isEqualTo(2);
        assertThat(page.founder()).isFalse();
        assertThat(page.grades()).isEqualTo(Map.of(Trait.SIZE, 4, Trait.YIELD, 3, Trait.FERTILITY, 5));
        assertThat(page.mood()).isEqualTo(Feeling.CALM);
        assertThat(page.mother()).isEqualTo(new Parent(Samples.DAISY, "Daisy", true));
        assertThat(page.father()).isEqualTo(new Parent(Samples.OLD_TOM, "Old Tom", true));
        assertThat(page.rareTrait()).isEqualTo("golden_fleece");
        assertThat(page.rareTraitState()).isEqualTo(RareTraitState.CARRIED);
    }

    @Test
    void parentsBredBeforeSexesAreShownByTheirSex() {
        // Before Husbandry 0.6.0, the game's order put Old Tom down as the mother and Daisy as the father.
        var bredBeforeSexes = Samples.bramble().toBuilder()
                .origin(new BredOrigin(Samples.OLD_TOM, Samples.DAISY, Set.of()))
                .build();
        core.studbook().register(Samples.founder(Samples.DAISY), "Daisy");
        core.studbook().register(Samples.founder(Samples.OLD_TOM, Sex.MALE), "Old Tom");

        var page = ledger.read(tracked(bredBeforeSexes)).join();

        assertThat(page.mother().name()).isEqualTo("Daisy");
        assertThat(page.father().name()).isEqualTo("Old Tom");
    }

    @Test
    void aParentThatDiedIsStillShown() {
        core.studbook().register(Samples.founder(Samples.DAISY), "Daisy");
        core.studbook().register(Samples.founder(Samples.OLD_TOM), "Old Tom");
        core.studbook().recordDeath(Samples.founder(Samples.OLD_TOM), null,
                new DeadStatus(Samples.BORN, DeathCause.PLAYER));

        var page = ledger.read(tracked(Samples.bramble())).join();

        assertThat(page.father()).isEqualTo(new Parent(Samples.OLD_TOM, "Old Tom", false));
    }

    @Test
    void aParentMissingFromTheStudbookIsShownUnnamed() {
        var page = ledger.read(tracked(Samples.bramble())).join();

        assertThat(page.mother()).isEqualTo(new Parent(Samples.DAISY, null, true));
    }

    @Test
    void aPageShowsHowTheAnimalFeelsNow() {
        var bramble = tracked(Samples.bramble());
        new HolderMoodRepository(new SafeDecoder(NOPLogger.NOP_LOGGER)).save(bramble, new Mood(85));

        assertThat(ledger.read(bramble).join().mood()).isEqualTo(Feeling.HAPPY);
    }

    @Test
    void anAnimalSeenForTheFirstTimeGetsAFounderPage() {
        var sheep = new MemoryHolder(UUID.randomUUID());

        var page = ledger.read(sheep).join();

        assertThat(page.founder()).isTrue();
        assertThat(page.generation()).isZero();
        assertThat(page.mother()).isNull();
        assertThat(page.grades()).containsOnlyKeys(Trait.SIZE, Trait.YIELD, Trait.FERTILITY);
        assertThat(core.livestock().find(sheep)).isPresent();
    }

    @Test
    void readingAnUnnamedFounderWritesNothingToTheStudbook() {
        var sheep = new MemoryHolder(UUID.randomUUID());

        ledger.read(sheep).join();

        assertThat(core.studbook().find(sheep.id()).join()).isEmpty();
    }

    @Test
    void readingRecordsTheCurrentName() {
        var bramble = tracked(Samples.bramble());
        bramble.name("Bramble");

        ledger.read(bramble).join();

        assertThat(core.studbook().find(Samples.BRAMBLE).join()).contains(
                StudbookEntry.of(Samples.bramble()).withName("Bramble"));
    }

    @Test
    void aRamShowsTheRareTraitFromOneCopy() {
        var ram = Samples.founder(UUID.randomUUID(), Sex.MALE);

        assertThat(ledger.read(tracked(ram)).join().rareTraitState()).isEqualTo(RareTraitState.SHOWN);
    }

    @Test
    void aRareTraitWithTwoCopiesShows() {
        var shows = Samples.founder(UUID.randomUUID()).toBuilder()
                .genome(Samples.sheepGenome().toBuilder().rareTrait("golden_fleece", Genome.TWO_COPIES).build())
                .build();

        assertThat(ledger.read(tracked(shows)).join().rareTraitState()).isEqualTo(RareTraitState.SHOWN);
    }

    @Test
    void speciesHusbandryDoesntKeepHaveNoPage() {
        var villager = new MemoryHolder(UUID.randomUUID(), "villager");

        assertThat(ledger.hasPage(villager)).isFalse();
        assertThatIllegalArgumentException().isThrownBy(() -> ledger.read(villager));
        assertThat(villager.trees()).isEmpty();
    }

    @Test
    void rareTraitStatesFollowTheCopiesAndChromosomes() {
        var oneCopy = Samples.sheepGenome();
        var twoCopies = oneCopy.toBuilder().rareTrait("golden_fleece", Genome.TWO_COPIES).build();

        assertThat(RareTraitState.of(Genome.EMPTY, "golden_fleece", 2)).isEqualTo(RareTraitState.NONE);
        assertThat(RareTraitState.of(oneCopy, "golden_fleece", 2)).isEqualTo(RareTraitState.CARRIED);
        assertThat(RareTraitState.of(oneCopy, "golden_fleece", 1)).isEqualTo(RareTraitState.SHOWN);
        assertThat(RareTraitState.of(twoCopies, "golden_fleece", 2)).isEqualTo(RareTraitState.SHOWN);
    }

    private MemoryHolder tracked(Livestock animal) {
        var holder = new MemoryHolder(animal.id());
        core.livestock().add(holder, animal);
        return holder;
    }

    @Test
    void aCropsPageShowsItsStrainsGrades() {
        var crop = new MemoryHolder(UUID.randomUUID());
        core.crops().give(crop, new CropStrain(WHEAT, Genome.builder()
                .trait(Trait.YIELD, GenePair.of(5, 4))
                .trait(Trait.GROWTH, GenePair.of(2, 1))
                .build()));

        var page = ledger.read(crop, WHEAT, new MemoryHolder(UUID.randomUUID()), NOW);

        assertThat(page.crop()).isEqualTo(WHEAT);
        assertThat(page.knownStrain()).isTrue();
        assertThat(page.grade(Trait.YIELD)).isEqualTo(5);
        assertThat(page.grade(Trait.GROWTH)).isEqualTo(2);
    }

    @Test
    void aCropWithoutAStrainHasAPageSayingSo() {
        var page = ledger.read(new MemoryHolder(UUID.randomUUID()), WHEAT, new MemoryHolder(UUID.randomUUID()), NOW);

        assertThat(page.knownStrain()).isFalse();
        assertThat(page.grade(Trait.YIELD)).isZero();
    }

    @Test
    void aCropsPageShowsTheSoilItGrowsIn() {
        var farmland = farmed(50, CARROTS);

        var page = ledger.read(new MemoryHolder(UUID.randomUUID()), WHEAT, farmland, NOW);

        assertThat(page.soil()).isEqualTo(new SoilPage(3, CARROTS));
    }

    @Test
    void farmlandsPageShowsItsSoil() {
        assertThat(ledger.read(farmed(50, CARROTS), NOW)).isEqualTo(new SoilPage(3, CARROTS));
        assertThat(ledger.read(new MemoryHolder(UUID.randomUUID()), NOW)).isEqualTo(new SoilPage(5, null));
    }

    private static MemoryHolder farmed(int fertility, String lastCrop) {
        var farmland = new MemoryHolder(UUID.randomUUID());
        new HolderSoilRepository(new SafeDecoder(NOPLogger.NOP_LOGGER))
                .save(farmland, new SoilPatch(fertility, lastCrop, NOW));
        return farmland;
    }
}
