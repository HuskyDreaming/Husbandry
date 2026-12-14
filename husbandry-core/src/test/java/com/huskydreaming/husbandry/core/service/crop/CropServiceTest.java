package com.huskydreaming.husbandry.core.service.crop;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.TestCores;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class CropServiceTest {

    private static final String WHEAT = "wheat";
    private static final String CARROTS = "carrots";
    private static final int TRIES = 2000;
    /** Soil that gives a crop's whole harvest, and soil worn down to give half. */
    private static final double FRESH_SOIL = 1;
    private static final double HALF_SOIL = 0.5;

    private final HusbandryCore core = TestCores.inMemory(TestCores.settings().withGenetics(TestCores.NO_CHANCE));
    private final CropService crops = core.crops();

    @AfterEach
    void close() {
        core.close();
    }

    @Test
    void seedsAndCropsHaveNoStrainUntilGivenOne() {
        assertThat(crops.find(holder(), WHEAT)).isEmpty();
    }

    @Test
    void aStrainStaysWithWhatItIsGiven() {
        var seeds = holder();
        var strain = strain(WHEAT, 4, 2);

        crops.give(seeds, strain);

        assertThat(crops.find(seeds, WHEAT)).contains(strain);
    }

    @Test
    void anotherCropsStrainIsntThisCropsStrain() {
        var crop = holder();
        crops.give(crop, strain(WHEAT, 4, 2));

        assertThat(crops.find(crop, CARROTS)).isEmpty();
    }

    @Test
    void aHarvestedCropForgetsItsStrain() {
        var crop = holder();
        crops.give(crop, strain(WHEAT, 4, 2));

        crops.forget(crop);

        assertThat(crops.find(crop, WHEAT)).isEmpty();
    }

    @Test
    void aNewStrainHasRandomGenesForEveryCropTrait() {
        var strain = crops.found(CARROTS);

        assertThat(strain.crop()).isEqualTo(CARROTS);
        assertThat(strain.genome().traits().keySet()).containsExactlyInAnyOrderElementsOf(CropStrain.TRAITS);
    }

    @Test
    void aCropAmongItsOwnStrainGivesSeedsOfItsOwnStrain() {
        var strain = strain(WHEAT, 4, 2);

        assertThat(crops.seeds(strain, List.of())).isEqualTo(strain);
        assertThat(crops.seeds(strain, List.of(strain, strain(WHEAT, 4, 2)))).isEqualTo(strain);
    }

    @Test
    void anotherStrainBesideItCrossesTheSeeds() {
        var seeds = crops.seeds(strain(WHEAT, 5, 5), List.of(strain(WHEAT, 1, 1)));

        assertThat(seeds.crop()).isEqualTo(WHEAT);
        assertThat(seeds.genome().gene(Trait.YIELD)).contains(GenePair.of(5, 1));
        assertThat(seeds.genome().gene(Trait.GROWTH)).contains(GenePair.of(5, 1));
    }

    @Test
    void anotherCropBesideItDoesntPollinateIt() {
        var strain = strain(WHEAT, 5, 5);

        assertThat(crops.seeds(strain, List.of(strain(CARROTS, 1, 1)))).isEqualTo(strain);
    }

    @Test
    void eachOfSeveralStrainsBesideItCanPollinateIt() {
        var pollen = new HashSet<Integer>();

        for (int harvest = 0; harvest < 200; harvest++) {
            var seeds = crops.seeds(strain(WHEAT, 5, 5), List.of(strain(WHEAT, 1, 1), strain(WHEAT, 2, 2)));
            pollen.add(seeds.genome().gene(Trait.YIELD).orElseThrow().second());
        }

        assertThat(pollen).containsExactlyInAnyOrder(1, 2);
    }

    @Test
    void yieldStarsChangeTheHarvest() {
        assertThat(harvest(strain(WHEAT, 5, 3), 2)).isEqualTo(3);
        assertThat(harvest(strain(WHEAT, 3, 3), 2)).isEqualTo(2);
        assertThat(harvest(strain(WHEAT, 1, 3), 5)).isEqualTo(3);
    }

    @Test
    void aPoorCropStillGivesSomethingWhenVanillaWould() {
        assertThat(harvest(strain(WHEAT, 1, 3), 1)).isEqualTo(1);
        assertThat(harvest(strain(WHEAT, 5, 3), 0)).isZero();
    }

    @Test
    void anUnevenHarvestComesOutRightOnAverage() {
        var strain = strain(WHEAT, 4, 3);

        double average = IntStream.range(0, TRIES).map(_ -> harvest(strain, 2)).average().orElseThrow();

        assertThat(average).isBetween(2.4, 2.6);
    }

    @Test
    void aCropWithoutAStrainGivesAsInVanillaInFreshSoil() {
        assertThat(crops.harvest(Optional.empty(), FRESH_SOIL, 3, false)).isEqualTo(3);
    }

    @Test
    void wornSoilShrinksTheHarvestOnTopOfTheStrain() {
        var strong = Optional.of(strain(WHEAT, 5, 3));

        double ordinary = IntStream.range(0, TRIES)
                .map(_ -> crops.harvest(Optional.empty(), HALF_SOIL, 4, false)).average().orElseThrow();
        double strained = IntStream.range(0, TRIES)
                .map(_ -> crops.harvest(strong, HALF_SOIL, 2, false)).average().orElseThrow();

        assertThat(ordinary).isEqualTo(2);
        assertThat(strained).isBetween(1.4, 1.6);
    }

    /** Wheat always gives one wheat in vanilla, so worn soil could do nothing to it if it always gave at least one. */
    @Test
    void wornSoilSometimesTakesAWholeHarvest() {
        var poor = Optional.of(strain(WHEAT, 1, 3));

        var harvests = IntStream.range(0, TRIES).map(_ -> crops.harvest(poor, HALF_SOIL, 1, false)).boxed().toList();

        assertThat(harvests).contains(0, 1);
        assertThat(harvests.stream().mapToInt(Integer::intValue).average().orElseThrow()).isBetween(0.45, 0.55);
    }

    @Test
    void aHarvestThatIsItsOwnSeedsAlwaysLeavesOneToPlant() {
        var harvests = IntStream.range(0, TRIES).map(_ -> crops.harvest(Optional.empty(), HALF_SOIL, 1, true));

        assertThat(harvests.min().orElseThrow()).isOne();
    }

    @Test
    void growthStarsChangeHowFastItGrows() {
        var slow = strain(WHEAT, 3, 1);
        var vanilla = strain(WHEAT, 3, 3);
        var fast = strain(WHEAT, 3, 5);

        double slowStages = IntStream.range(0, TRIES).map(_ -> crops.growthStages(slow)).average().orElseThrow();
        double fastStages = IntStream.range(0, TRIES).map(_ -> crops.growthStages(fast)).average().orElseThrow();

        assertThat(slowStages).isBetween(0.45, 0.55);
        assertThat(crops.growthStages(vanilla)).isOne();
        assertThat(fastStages).isBetween(1.45, 1.55);
    }

    @Test
    void aStrainWithoutATraitIsVanillaInIt() {
        var noGenes = new CropStrain(WHEAT, Genome.EMPTY);

        assertThat(harvest(noGenes, 3)).isEqualTo(3);
        assertThat(crops.growthStages(noGenes)).isOne();
    }

    /** A strain's harvest in fresh soil, of a crop whose harvest isn't its seeds. */
    private int harvest(CropStrain strain, int vanillaCount) {
        return crops.harvest(Optional.of(strain), FRESH_SOIL, vanillaCount, false);
    }

    private static MemoryHolder holder() {
        return new MemoryHolder(UUID.randomUUID());
    }

    /** A strain with both copies of yield at one grade and both copies of growth at the other. */
    private static CropStrain strain(String crop, int yield, int growth) {
        return new CropStrain(crop, Genome.builder()
                .trait(Trait.YIELD, GenePair.of(yield, yield))
                .trait(Trait.GROWTH, GenePair.of(growth, growth))
                .build());
    }
}
