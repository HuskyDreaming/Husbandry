package com.huskydreaming.husbandry.core.service.effect;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.TestCores;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class EffectServiceTest {

    /** Every roll comes up: {@code nextDouble()} is always 0. */
    private static final RandomGenerator ALWAYS = () -> 0L;
    /** No roll comes up: {@code nextDouble()} is always just under 1. */
    private static final RandomGenerator NEVER = () -> -1L;

    private static final int VANILLA_COOLDOWN = 6000;

    private HusbandryCore core = TestCores.inMemory();

    @AfterEach
    void close() {
        core.close();
    }

    @Test
    void fiveStarsGiveTheMost() {
        var effects = core.effects();
        var best = tracked(5);

        assertThat(effects.size(best)).isEqualTo(1.1);
        assertThat(effects.produce(best, 2)).isEqualTo(4);
        assertThat(effects.eggTime(best, 6000)).isEqualTo(3600);
        assertThat(effects.breedingCooldown(best, VANILLA_COOLDOWN)).isEqualTo(3000);
    }

    @Test
    void oneStarGivesTheLeastButNeverNothing() {
        var effects = core.effects();
        var worst = tracked(1);

        assertThat(effects.size(worst)).isEqualTo(0.85);
        assertThat(effects.produce(worst, 2)).isEqualTo(1);
        assertThat(effects.produce(worst, 0)).isZero();
        assertThat(effects.eggTime(worst, 6000)).isEqualTo(9000);
        assertThat(effects.breedingCooldown(worst, VANILLA_COOLDOWN)).isEqualTo(12000);
    }

    @Test
    void threeStarsAndUntrackedAnimalsBehaveAsInVanilla() {
        useRandom(ALWAYS);
        var effects = core.effects();
        var average = tracked(3);
        var untracked = new MemoryHolder(UUID.randomUUID());
        var zombie = new MemoryHolder(UUID.randomUUID(), "zombie");

        for (var animal : new MemoryHolder[] {average, untracked, zombie}) {
            assertThat(effects.size(animal)).isEqualTo(1.0);
            assertThat(effects.produce(animal, 2)).isEqualTo(2);
            assertThat(effects.eggTime(animal, 6000)).isEqualTo(6000);
            assertThat(effects.breedingCooldown(animal, VANILLA_COOLDOWN)).isEqualTo(VANILLA_COOLDOWN);
            assertThat(effects.milkRunsDry(animal)).isFalse();
            assertThat(effects.givesExtraMilk(animal)).isFalse();
        }
    }

    @Test
    void readingEffectsNeverStartsTrackingAnAnimal() {
        var untracked = new MemoryHolder(UUID.randomUUID());

        core.effects().size(untracked);

        assertThat(untracked.trees()).isEmpty();
    }

    @Test
    void lowYieldMilkSometimesRunsDry() {
        useRandom(ALWAYS);
        var poor = tracked(1);

        assertThat(core.effects().milkRunsDry(poor)).isTrue();
        assertThat(core.effects().givesExtraMilk(poor)).isFalse();

        useRandom(NEVER);
        assertThat(core.effects().milkRunsDry(tracked(1))).isFalse();
    }

    @Test
    void highYieldMilkSometimesFillsAnotherBucket() {
        useRandom(ALWAYS);
        var rich = tracked(5);

        assertThat(core.effects().givesExtraMilk(rich)).isTrue();
        assertThat(core.effects().milkRunsDry(rich)).isFalse();

        useRandom(NEVER);
        assertThat(core.effects().givesExtraMilk(tracked(5))).isFalse();
    }

    @Test
    void aHenLayingAtVanillaTimesLaysAsManyEggsOnAverageAsHerYieldSays() {
        useRandom(ALWAYS);
        assertThat(core.effects().eggsAtVanillaTimes(tracked(1), 1)).isEqualTo(1);
        assertThat(core.effects().eggsAtVanillaTimes(tracked(5), 1)).isEqualTo(2);

        useRandom(NEVER);
        assertThat(core.effects().eggsAtVanillaTimes(tracked(1), 1)).isZero();
        assertThat(core.effects().eggsAtVanillaTimes(tracked(5), 1)).isEqualTo(1);
    }

    @Test
    void anAverageOrUntrackedHenLaysAtVanillaTimesAsInVanilla() {
        useRandom(ALWAYS);
        assertThat(core.effects().eggsAtVanillaTimes(tracked(3), 1)).isEqualTo(1);
        assertThat(core.effects().eggsAtVanillaTimes(new MemoryHolder(UUID.randomUUID()), 1)).isEqualTo(1);
    }

    @Test
    void anAnimalMissingATraitBehavesAsInVanillaForIt() {
        var animal = new MemoryHolder(UUID.randomUUID());
        core.livestock().add(animal, Samples.founder(animal.id()).toBuilder()
                .genome(Genome.builder().trait(Trait.YIELD, GenePair.of(5, 5)).build())
                .build());

        assertThat(core.effects().size(animal)).isEqualTo(1.0);
        assertThat(core.effects().produce(animal, 2)).isEqualTo(4);
    }

    /** A tracked sheep with this grade in every trait. */
    @Test
    void onlyFemalesGiveMilkOrLayEggs() {
        var effects = core.effects();
        var female = tracked(3);
        var male = new MemoryHolder(UUID.randomUUID());
        core.livestock().add(male, Samples.founder(male.id(), Sex.MALE));

        assertThat(effects.givesMilkOrEggs(female)).isTrue();
        assertThat(effects.givesMilkOrEggs(male)).isFalse();
        assertThat(effects.givesMilkOrEggs(new MemoryHolder(UUID.randomUUID()))).isTrue();
    }

    private MemoryHolder tracked(int grade) {
        var animal = new MemoryHolder(UUID.randomUUID());
        var genes = GenePair.of(grade, grade);
        core.livestock().add(animal, Samples.founder(animal.id()).toBuilder()
                .genome(Genome.builder()
                        .trait(Trait.SIZE, genes)
                        .trait(Trait.YIELD, genes)
                        .trait(Trait.FERTILITY, genes)
                        .build())
                .build());
        return animal;
    }

    private void useRandom(RandomGenerator random) {
        core.close();
        core = TestCores.inMemory(TestCores.settings().withRandom(random));
    }
}
