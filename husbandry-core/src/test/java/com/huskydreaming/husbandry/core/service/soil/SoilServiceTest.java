package com.huskydreaming.husbandry.core.service.soil;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.TestCores;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderSoilRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

/** With the default rules: the same crop wears 20, another 4, soil recovers 5 a day, and bone meal adds 10. */
class SoilServiceTest {

    private static final String WHEAT = "wheat";
    private static final String CARROTS = "carrots";
    private static final long DAY = SoilRules.TICKS_PER_DAY;
    /** How long soil takes to regain a point. */
    private static final long POINT = DAY / 5;
    private static final long NOW = 10 * DAY;

    private final HusbandryCore core = TestCores.inMemory();
    private final SoilService soil = core.soil();
    private final SoilRepository stored = new HolderSoilRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));
    private final MemoryHolder farmland = new MemoryHolder(UUID.randomUUID());

    @AfterEach
    void close() {
        core.close();
    }

    @Test
    void untouchedSoilIsRichAndGivesTheWholeHarvest() {
        assertThat(fertility(NOW)).isEqualTo(SoilPatch.MAX_FERTILITY);
        assertThat(soil.grade(soil.find(farmland, NOW))).isEqualTo(5);
        assertThat(soil.harvest(farmland, WHEAT, NOW)).isEqualTo(1.0);
    }

    @Test
    void readingSoilStoresNothing() {
        soil.find(farmland, NOW);

        assertThat(farmland.trees()).isEmpty();
    }

    @Test
    void theFirstHarvestWearsSoilALittleAndIsRemembered() {
        soil.harvest(farmland, WHEAT, NOW);

        assertThat(fertility(NOW)).isEqualTo(96);
        assertThat(soil.find(farmland, NOW).findLastCrop()).contains(WHEAT);
    }

    @Test
    void growingTheSameCropAgainWearsSoilFaster() {
        farmed(50, WHEAT);

        soil.harvest(farmland, WHEAT, NOW);

        assertThat(fertility(NOW)).isEqualTo(30);
    }

    @Test
    void rotatingCropsSparesTheSoil() {
        farmed(50, WHEAT);

        soil.harvest(farmland, CARROTS, NOW);

        assertThat(fertility(NOW)).isEqualTo(46);
        assertThat(soil.find(farmland, NOW).findLastCrop()).contains(CARROTS);
    }

    @Test
    void aHarvestGetsWhatTheSoilItGrewInAllowsBeforeItWearsIt() {
        farmed(20, WHEAT);

        assertThat(soil.harvest(farmland, WHEAT, NOW)).isEqualTo(0.65);
        assertThat(soil.grade(soil.find(farmland, NOW))).isOne();
    }

    @Test
    void soilWearsNoFurtherThanWornOut() {
        farmed(5, WHEAT);

        soil.harvest(farmland, WHEAT, NOW);

        assertThat(fertility(NOW)).isEqualTo(SoilPatch.MIN_FERTILITY);
    }

    @Test
    void eachGradeCoversAFifthOfTheFertility() {
        assertThat(gradeAt(0)).isEqualTo(1);
        assertThat(gradeAt(19)).isEqualTo(1);
        assertThat(gradeAt(20)).isEqualTo(2);
        assertThat(gradeAt(59)).isEqualTo(3);
        assertThat(gradeAt(79)).isEqualTo(4);
        assertThat(gradeAt(80)).isEqualTo(5);
        assertThat(gradeAt(100)).isEqualTo(5);
    }

    @Test
    void soilRecoversFivePointsADay() {
        farmed(50, WHEAT);

        assertThat(fertility(NOW + DAY)).isEqualTo(55);
    }

    @Test
    void soilRecoversWholePointsAndKeepsTheTimeTowardsTheNext() {
        farmed(50, WHEAT);
        assertThat(fertility(NOW + POINT - 1)).isEqualTo(50);

        // Half way to a second point, a harvest wears it from 51 to 47, and the half is kept.
        soil.harvest(farmland, CARROTS, NOW + POINT + POINT / 2);

        assertThat(fertility(NOW + 2 * POINT - 1)).isEqualTo(47);
        assertThat(fertility(NOW + 2 * POINT)).isEqualTo(48);
    }

    @Test
    void restedSoilBecomesRichAgainAndRemembersItsLastCrop() {
        farmed(90, WHEAT);

        var rested = soil.find(farmland, NOW + 10 * DAY);

        assertThat(rested.fertility()).isEqualTo(SoilPatch.MAX_FERTILITY);
        assertThat(rested.findLastCrop()).contains(WHEAT);
    }

    @Test
    void whenTheGameTimeGoesBackSoilRecoversAgainFromThen() {
        farmed(50, WHEAT);
        long copied = NOW - DAY;

        assertThat(fertility(copied)).isEqualTo(50);
        soil.harvest(farmland, CARROTS, copied);

        assertThat(fertility(copied + DAY)).isEqualTo(51);
    }

    @Test
    void boneMealEnrichesSoil() {
        farmed(50, WHEAT);

        assertThat(soil.enrich(farmland, NOW)).isTrue();

        assertThat(fertility(NOW)).isEqualTo(60);
    }

    @Test
    void boneMealCantMakeSoilRicherThanRich() {
        farmed(95, WHEAT);

        assertThat(soil.enrich(farmland, NOW)).isTrue();
        assertThat(fertility(NOW)).isEqualTo(SoilPatch.MAX_FERTILITY);
        assertThat(soil.enrich(farmland, NOW)).isFalse();
    }

    @Test
    void boneMealOnUntouchedSoilIsNotUsed() {
        assertThat(soil.enrich(farmland, NOW)).isFalse();
        assertThat(farmland.trees()).isEmpty();
    }

    private void farmed(int fertility, String lastCrop) {
        stored.save(farmland, new SoilPatch(fertility, lastCrop, NOW));
    }

    private int fertility(long now) {
        return soil.find(farmland, now).fertility();
    }

    private int gradeAt(int fertility) {
        return soil.grade(SoilPatch.UNTOUCHED.withFertility(fertility));
    }
}
