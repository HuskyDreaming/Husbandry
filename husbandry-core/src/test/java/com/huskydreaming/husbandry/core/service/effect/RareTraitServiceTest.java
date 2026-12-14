package com.huskydreaming.husbandry.core.service.effect;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.TestCores;
import com.huskydreaming.husbandry.core.service.livestock.RareTraits;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesCatalog;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RareTraitServiceTest {

    /** Every roll comes up: {@code nextDouble()} is always 0, and so is {@code nextInt}. */
    private static final RandomGenerator ALWAYS = () -> 0L;
    /** No roll comes up: {@code nextDouble()} is always just under 1. */
    private static final RandomGenerator NEVER = () -> -1L;

    private HusbandryCore core = TestCores.inMemory();

    @AfterEach
    void close() {
        core.close();
    }

    @Test
    void aMaleMammalShowsItsRareTraitFromOneCopyAndAFemaleNeedsTwo() {
        var rareTraits = core.rareTraits();

        assertThat(rareTraits.givesRichMilk(animal("cow", Sex.MALE, 1))).isTrue();
        assertThat(rareTraits.givesRichMilk(animal("cow", Sex.FEMALE, 1))).isFalse();
        assertThat(rareTraits.givesRichMilk(animal("cow", Sex.FEMALE, 2))).isTrue();
        assertThat(rareTraits.givesRichMilk(animal("cow", Sex.FEMALE, 0))).isFalse();
    }

    @Test
    void aHenShowsItsRareTraitFromOneCopyAndARoosterNeedsTwo() {
        var rareTraits = core.rareTraits();

        assertThat(rareTraits.laysDoubleYolks(animal("chicken", Sex.FEMALE, 1))).isTrue();
        assertThat(rareTraits.laysDoubleYolks(animal("chicken", Sex.MALE, 1))).isFalse();
    }

    @Test
    void anAnimalHusbandryDoesntTrackShowsNothing() {
        var untracked = new MemoryHolder(UUID.randomUUID(), "cow");

        assertThat(core.rareTraits().givesRichMilk(untracked)).isFalse();
        assertThat(core.livestock().find(untracked)).isEmpty();
    }

    @Test
    void aGoldenFleeceSometimesGivesGoldNuggets() {
        useRandom(ALWAYS);
        var golden = animal("sheep", Sex.FEMALE, 2);

        assertThat(core.rareTraits().goldNuggets(golden)).isOne();
        assertThat(core.rareTraits().goldNuggets(animal("sheep", Sex.FEMALE, 1))).isZero();

        useRandom(NEVER);
        assertThat(core.rareTraits().goldNuggets(animal("sheep", Sex.FEMALE, 2))).isZero();
    }

    @Test
    void goldNuggetsComeOneToThreeAtATime() {
        var counts = new java.util.TreeSet<Integer>();
        var golden = animal("sheep", Sex.MALE, 1);
        for (int shearing = 0; shearing < 200; shearing++) {
            counts.add(core.rareTraits().goldNuggets(golden));
        }

        assertThat(counts).containsExactly(0, 1, 2, 3);
    }

    @Test
    void aDoubleYolkedHenSometimesLaysTwoAndItsEggsHatchMoreChicks() {
        useRandom(ALWAYS);
        var rareTraits = core.rareTraits();

        assertThat(rareTraits.laysTwoEggs(animal("chicken", Sex.FEMALE, 1))).isTrue();
        assertThat(rareTraits.laysTwoEggs(animal("chicken", Sex.FEMALE, 0))).isFalse();
        assertThat(rareTraits.hatches(false)).isTrue();
        assertThat(rareTraits.chicks(1)).isEqualTo(2);
        assertThat(rareTraits.chicks(4)).isEqualTo(4);

        useRandom(NEVER);
        assertThat(core.rareTraits().hatches(false)).isFalse();
        assertThat(core.rareTraits().hatches(true)).isTrue();
    }

    @Test
    void aLuckyFootedRabbitOftenDropsItsFoot() {
        useRandom(ALWAYS);

        assertThat(core.rareTraits().dropsLuckyFoot(animal("rabbit", Sex.MALE, 1))).isTrue();
        assertThat(core.rareTraits().dropsLuckyFoot(animal("rabbit", Sex.FEMALE, 1))).isFalse();
    }

    @Test
    void aTruffleSnoutDigsUpMushroomsAndNowAndThenTreasure() {
        useRandom(ALWAYS);
        var pig = animal("pig", Sex.MALE, 1);

        assertThat(core.rareTraits().dig(pig)).contains(DigFind.TREASURE);
        assertThat(core.rareTraits().dig(animal("pig", Sex.FEMALE, 1))).isEmpty();

        useRandom(NEVER);
        assertThat(core.rareTraits().dig(animal("pig", Sex.MALE, 1))).isEmpty();
    }

    @Test
    void mostOfWhatAPigDigsUpIsMushrooms() {
        var pig = animal("pig", Sex.MALE, 1);
        var finds = new java.util.EnumMap<DigFind, Integer>(DigFind.class);
        for (int dig = 0; dig < 5000; dig++) {
            core.rareTraits().dig(pig).ifPresent(find -> finds.merge(find, 1, Integer::sum));
        }

        // About 1000 finds: 1 in 5 tries. About 100 treasures, and the rest mushrooms of both colors.
        assertThat(finds.values().stream().mapToInt(Integer::intValue).sum()).isBetween(850, 1150);
        assertThat(finds.get(DigFind.TREASURE)).isBetween(60, 150);
        assertThat(finds.get(DigFind.BROWN_MUSHROOM)).isBetween(350, 550);
        assertThat(finds.get(DigFind.RED_MUSHROOM)).isBetween(350, 550);
    }

    @Test
    void aSureFootedGoatIsOneThatShowsItsTrait() {
        assertThat(core.rareTraits().isSureFooted(animal("goat", Sex.MALE, 1))).isTrue();
        assertThat(core.rareTraits().isSureFooted(animal("goat", Sex.FEMALE, 1))).isFalse();
    }

    /** A tracked founder of this species and sex, with this many copies of its species' rare trait. */
    private MemoryHolder animal(String species, Sex sex, int copies) {
        var holder = new MemoryHolder(UUID.randomUUID(), species);
        var rareTrait = SpeciesCatalog.DEFAULT.find(species).orElseThrow().rareTrait();
        var genome = Genome.builder();
        Samples.founder(holder.id()).genome().traits().forEach(genome::trait);
        if (copies > 0) {
            genome.rareTrait(rareTrait, copies);
        }
        core.livestock().add(holder, Samples.founder(holder.id(), sex).toBuilder()
                .species(species)
                .genome(genome.build())
                .build());
        return holder;
    }

    private void useRandom(RandomGenerator random) {
        core.close();
        core = TestCores.inMemory(TestCores.settings().withRandom(random));
    }
}
