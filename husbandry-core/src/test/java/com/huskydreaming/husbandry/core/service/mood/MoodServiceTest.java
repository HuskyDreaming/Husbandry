package com.huskydreaming.husbandry.core.service.mood;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.mood.Feeling;
import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.TestCores;
import com.huskydreaming.husbandry.core.repository.MoodRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderMoodRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.time.Duration;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

/**
 * With the default rules: home ground and open sky each add 15 to calm's 50, each neighbour beyond 4 takes 5, a mood
 * moves 5 a check, being fed by hand adds 10 and being hurt takes 15.
 */
class MoodServiceTest {

    /** Every roll comes up: {@code nextDouble()} is always 0. */
    private static final RandomGenerator ALWAYS = () -> 0L;

    private static final Surroundings PASTURE = new Surroundings(true, true, 0);
    private static final Surroundings BARN = new Surroundings(false, false, 0);
    /** A dozen others within reach, with no grass or sky. */
    private static final Surroundings CRAMPED = new Surroundings(false, false, 12);

    private final MoodRepository stored = new HolderMoodRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));
    private HusbandryCore core = TestCores.inMemory();
    private MoodService moods = core.moods();
    private final MemoryHolder sheep = new MemoryHolder(UUID.randomUUID());

    @AfterEach
    void close() {
        core.close();
    }

    @Test
    void anAnimalStartsOutCalmAndReadingItStoresNothing() {
        assertThat(moods.find(sheep)).isEqualTo(Mood.CALM);
        assertThat(sheep.trees()).isEmpty();
    }

    @Test
    void grassSkyAndRoomCallForHappiness() {
        assertThat(moods.target(PASTURE)).isEqualTo(80);
        assertThat(moods.target(new Surroundings(true, false, 4))).isEqualTo(65);
        assertThat(moods.target(BARN)).isEqualTo(Mood.CALM.level());
    }

    @Test
    void eachNeighbourBeyondTheComfortableOnesCrowdsItMore() {
        assertThat(moods.target(new Surroundings(false, false, 5))).isEqualTo(45);
        assertThat(moods.target(CRAMPED)).isEqualTo(10);
        assertThat(moods.target(new Surroundings(true, true, 1_000))).isEqualTo(Mood.MIN_LEVEL);
    }

    @Test
    void whatTheSurroundingsCallForIsNeverPastTheHighestLevel() {
        useRules(MoodRules.DEFAULT.withHomeGround(40).withOpenSky(40));

        assertThat(moods.target(PASTURE)).isEqualTo(Mood.MAX_LEVEL);
    }

    @Test
    void aMoodMovesTowardItsSurroundingsALittleEachCheck() {
        assertThat(moods.settle(sheep, PASTURE)).isEqualTo(new Mood(55));

        for (int check = 0; check < 10; check++) {
            moods.settle(sheep, PASTURE);
        }

        assertThat(moods.find(sheep)).isEqualTo(new Mood(80));
        assertThat(moods.find(sheep).feeling()).isEqualTo(Feeling.HAPPY);
    }

    @Test
    void crowdingMakesAnAnimalMiserableButNoMoreThanItsSurroundingsSay() {
        for (int check = 0; check < 20; check++) {
            moods.settle(sheep, CRAMPED);
        }

        assertThat(moods.find(sheep)).isEqualTo(new Mood(10));
        assertThat(moods.find(sheep).feeling()).isEqualTo(Feeling.MISERABLE);
    }

    @Test
    void aMoodNeverOvershootsWhatItsSurroundingsCallFor() {
        stored.save(sheep, new Mood(53));

        assertThat(moods.settle(sheep, BARN)).isEqualTo(Mood.CALM);
        assertThat(sheep.trees()).as("a calm mood isn't stored").isEmpty();
    }

    @Test
    void beingFedByHandCheersAnAnimalUpAndBeingHurtUpsetsIt() {
        moods.fedByHand(sheep);
        assertThat(moods.find(sheep)).isEqualTo(new Mood(60));

        moods.hurt(sheep);
        assertThat(moods.find(sheep)).isEqualTo(new Mood(45));
    }

    @Test
    void aMoodStaysWithinItsLevels() {
        stored.save(sheep, new Mood(95));
        moods.fedByHand(sheep);
        assertThat(moods.find(sheep)).isEqualTo(new Mood(Mood.MAX_LEVEL));

        stored.save(sheep, new Mood(5));
        moods.hurt(sheep);
        assertThat(moods.find(sheep)).isEqualTo(new Mood(Mood.MIN_LEVEL));
    }

    @Test
    void aMiserableAnimalWontBreedEvenWhenEveryRollComesUp() {
        useRandom(ALWAYS);
        stored.save(sheep, new Mood(10));

        assertThat(moods.willBreed(sheep)).isFalse();

        stored.save(sheep, new Mood(20));
        assertThat(moods.willBreed(sheep)).isTrue();
    }

    @Test
    void anyOtherAnimalBreedsAsUsual() {
        for (int level : new int[] {20, 50, 70, 100}) {
            stored.save(sheep, new Mood(level));

            assertThat(moods.willBreed(sheep)).as("at %d", level).isTrue();
        }
    }

    @Test
    void aHappyAnimalGivesMoreAndAMiserableOneLess() {
        assertThat(moods.yield(sheep)).isEqualTo(1.0);

        stored.save(sheep, new Mood(90));
        assertThat(moods.yield(sheep)).isEqualTo(1.25);

        stored.save(sheep, new Mood(10));
        assertThat(moods.yield(sheep)).isEqualTo(0.75);
    }

    @Test
    void anAnimalHusbandryDoesntKeepIsAlwaysCalmAndNeverStored() {
        var zombie = new MemoryHolder(UUID.randomUUID(), "zombie");

        moods.hurt(zombie);
        moods.fedByHand(zombie);
        moods.settle(zombie, CRAMPED);

        assertThat(moods.find(zombie)).isEqualTo(Mood.CALM);
        assertThat(moods.yield(zombie)).isEqualTo(1.0);
        assertThat(moods.willBreed(zombie)).isTrue();
        assertThat(zombie.trees()).isEmpty();
    }

    @Test
    void theFirstCheckComesWithinOneInterval() {
        var interval = moods.rules().checkInterval();

        for (int animal = 0; animal < 100; animal++) {
            assertThat(moods.firstCheck()).isPositive().isLessThanOrEqualTo(interval);
        }

        useRandom(ALWAYS);
        assertThat(moods.firstCheck()).isEqualTo(Duration.ofNanos(1));
    }

    private void useRandom(RandomGenerator random) {
        core.close();
        core = TestCores.inMemory(TestCores.settings().withRandom(random));
        moods = core.moods();
    }

    private void useRules(MoodRules rules) {
        core.close();
        core = TestCores.inMemory(TestCores.settings().withMood(rules));
        moods = core.moods();
    }
}
