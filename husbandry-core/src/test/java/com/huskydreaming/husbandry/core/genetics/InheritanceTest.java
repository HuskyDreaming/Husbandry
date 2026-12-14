package com.huskydreaming.husbandry.core.genetics;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.SexChromosomes;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import com.huskydreaming.husbandry.core.TestCores;
import java.util.HashSet;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/** Inheritance with seeded randomness, so the counts below are the same on every run. */
class InheritanceTest {

    private static final Species SHEEP = new Species("sheep", "golden_fleece", SexChromosomes.XY);
    private static final Species CHICKEN = new Species("chicken", "double_yolk", SexChromosomes.ZW);
    private static final int LITTERS = 4000;

    @Test
    void youngGetOneCopyOfEachGeneFromEachParent() {
        var inheritance = inheritance(TestCores.NO_CHANCE);
        var fromMother = new HashSet<Integer>();

        for (int litter = 0; litter < 200; litter++) {
            var size = sizeOf(lamb(inheritance, size(5, 3), size(2, 2), Kinship.NONE));
            fromMother.add(size.first());
            assertThat(size.second()).isEqualTo(2);
        }

        assertThat(fromMother).containsExactlyInAnyOrder(5, 3);
    }

    @Test
    void parentsStrongInBothCopiesAlwaysHaveStrongYoung() {
        var inheritance = inheritance(TestCores.NO_CHANCE);

        for (int litter = 0; litter < 100; litter++) {
            assertThat(sizeOf(lamb(inheritance, size(5, 5), size(5, 5), Kinship.NONE))).isEqualTo(GenePair.of(5, 5));
        }
    }

    @Test
    void youngOfRelatedParentsLoseGrades() {
        var inheritance = inheritance(TestCores.NO_CHANCE.withCloseKinPenalty(1));

        assertThat(sizeOf(lamb(inheritance, size(5, 5), size(5, 5), Kinship.CLOSE))).isEqualTo(GenePair.of(4, 4));
        assertThat(sizeOf(lamb(inheritance, size(5, 5), size(5, 5), Kinship.NONE))).isEqualTo(GenePair.of(5, 5));
        assertThat(sizeOf(lamb(inheritance, size(1, 1), size(1, 1), Kinship.CLOSE))).isEqualTo(GenePair.of(1, 1));
    }

    @Test
    void aMutationMovesACopyOneGradeUpOrDown() {
        var inheritance = inheritance(TestCores.NO_CHANCE.withMutationChance(1));
        var copies = new HashSet<Integer>();

        for (int litter = 0; litter < 200; litter++) {
            var size = sizeOf(lamb(inheritance, size(3, 3), size(3, 3), Kinship.NONE));
            copies.add(size.first());
            copies.add(size.second());
        }

        assertThat(copies).containsExactlyInAnyOrder(2, 4);
    }

    @Test
    void aTraitOnlyOneParentHasIsStillInherited() {
        var young = lamb(inheritance(TestCores.NO_CHANCE), size(4, 4), Genome.EMPTY, Kinship.NONE);

        assertThat(sizeOf(young).first()).isEqualTo(4);
    }

    @Test
    void halfOfAllYoungAreFemale() {
        var inheritance = inheritance(TestCores.NO_CHANCE);
        int females = 0;

        for (int litter = 0; litter < LITTERS; litter++) {
            females += inheritance.sex() == Sex.FEMALE ? 1 : 0;
        }

        assertThat(females / (double) LITTERS).isBetween(0.47, 0.53);
    }

    @Test
    void aCarrierEwesRamLambsShowTheRareTraitHalfTheTime() {
        var inheritance = inheritance(TestCores.NO_CHANCE);
        int shows = 0;

        for (int litter = 0; litter < LITTERS; litter++) {
            var ram = inheritance.childOf(SHEEP, carrying(Genome.ONE_COPY), size(3, 3), Sex.MALE, Kinship.NONE);
            shows += ram.shows("golden_fleece", 1) ? 1 : 0;
        }

        assertThat(shows / (double) LITTERS).isBetween(0.47, 0.53);
    }

    @Test
    void eweLambsOnlyShowTheRareTraitWhenTheirFatherShowsIt() {
        var inheritance = inheritance(TestCores.NO_CHANCE);
        var carrierEwe = carrying(Genome.ONE_COPY);
        int showsWithAPlainRam = 0;
        int showsWithAShowingRam = 0;
        int carriesWithAShowingRam = 0;

        for (int litter = 0; litter < LITTERS; litter++) {
            var plainRams = inheritance.childOf(SHEEP, carrierEwe, size(3, 3), Sex.FEMALE, Kinship.NONE);
            showsWithAPlainRam += plainRams.shows("golden_fleece", 2) ? 1 : 0;
            var showingRams = inheritance.childOf(SHEEP, carrierEwe, carrying(Genome.ONE_COPY), Sex.FEMALE,
                    Kinship.NONE);
            showsWithAShowingRam += showingRams.shows("golden_fleece", 2) ? 1 : 0;
            carriesWithAShowingRam += showingRams.carries("golden_fleece") ? 1 : 0;
        }

        assertThat(showsWithAPlainRam).isZero();
        assertThat(showsWithAShowingRam / (double) LITTERS).isBetween(0.47, 0.53);
        assertThat(carriesWithAShowingRam).isEqualTo(LITTERS);
    }

    @Test
    void ramLambsNeverGetTheRareTraitFromTheirFather() {
        var inheritance = inheritance(TestCores.NO_CHANCE);

        for (int litter = 0; litter < 100; litter++) {
            var ram = inheritance.childOf(SHEEP, size(3, 3), carrying(Genome.ONE_COPY), Sex.MALE, Kinship.NONE);
            assertThat(ram.carries("golden_fleece")).isFalse();
        }
    }

    @Test
    void aEweShowingTheRareTraitPassesItToEveryLamb() {
        var inheritance = inheritance(TestCores.NO_CHANCE);

        for (int litter = 0; litter < 100; litter++) {
            for (var sex : Sex.values()) {
                var lamb = inheritance.childOf(SHEEP, carrying(Genome.TWO_COPIES), size(3, 3), sex, Kinship.NONE);
                assertThat(lamb.copiesOf("golden_fleece")).isEqualTo(Genome.ONE_COPY);
            }
        }
    }

    @Test
    void inChickensItIsTheRoosterThatCarriesItHidden() {
        var inheritance = inheritance(TestCores.NO_CHANCE);
        var carrierRooster = size(3, 3).toBuilder().rareTrait("double_yolk", Genome.ONE_COPY).build();
        int hensShowing = 0;

        for (int litter = 0; litter < LITTERS; litter++) {
            var hen = inheritance.childOf(CHICKEN, size(3, 3), carrierRooster, Sex.FEMALE, Kinship.NONE);
            hensShowing += hen.shows("double_yolk", 1) ? 1 : 0;
            var rooster = inheritance.childOf(CHICKEN, size(3, 3), carrierRooster, Sex.MALE, Kinship.NONE);
            assertThat(rooster.shows("double_yolk", 2)).isFalse();
        }

        assertThat(hensShowing / (double) LITTERS).isBetween(0.47, 0.53);
    }

    @Test
    void foundersHaveEveryTraitAndCanCarryButNeverShowTheRareTrait() {
        var inheritance = inheritance(TestCores.NO_CHANCE.withFounderCarrierChance(1));

        var ewe = inheritance.founder(SHEEP, Sex.FEMALE);
        assertThat(ewe.traits()).containsOnlyKeys(Trait.SIZE, Trait.YIELD, Trait.FERTILITY);
        assertThat(ewe.copiesOf("golden_fleece")).isEqualTo(Genome.ONE_COPY);
        assertThat(inheritance.founder(SHEEP, Sex.MALE).carries("golden_fleece")).isFalse();
        assertThat(inheritance.founder(CHICKEN, Sex.MALE).copiesOf("double_yolk")).isEqualTo(Genome.ONE_COPY);
        assertThat(inheritance.founder(CHICKEN, Sex.FEMALE).carries("double_yolk")).isFalse();
    }

    @Test
    void mostFoundersAreAverageAndFewAreGreat() {
        var inheritance = inheritance(GeneticsRules.DEFAULT);
        int copies = 0;
        int fives = 0;
        long total = 0;

        for (int litter = 0; litter < LITTERS; litter++) {
            for (var gene : inheritance.founder(SHEEP, Sex.FEMALE).traits().values()) {
                for (int copy : new int[] {gene.first(), gene.second()}) {
                    copies++;
                    total += copy;
                    fives += copy == 5 ? 1 : 0;
                }
            }
        }

        assertThat(total / (double) copies).isBetween(2.55, 2.75);
        assertThat(fives / (double) copies).isBetween(0.04, 0.06);
    }

    @Test
    void aNewCropStrainHasEveryCropTrait() {
        var strain = inheritance(TestCores.NO_CHANCE).founderStrain();

        assertThat(strain.traits().keySet()).containsExactlyInAnyOrderElementsOf(CropStrain.TRAITS);
        assertThat(strain.rareTraits()).isEmpty();
    }

    @Test
    void crossedSeedsGetOneCopyOfEachGeneFromEachPlant() {
        var inheritance = inheritance(TestCores.NO_CHANCE);

        var seeds = inheritance.cross(crop(5, 5), crop(1, 1));

        assertThat(seeds.gene(Trait.YIELD)).contains(GenePair.of(5, 1));
        assertThat(seeds.gene(Trait.GROWTH)).contains(GenePair.of(5, 1));
    }

    @Test
    void crossingCropsNeverCostsAGradeTheWayBreedingKinDoes() {
        var inheritance = inheritance(TestCores.NO_CHANCE.withCloseKinPenalty(1).withDistantKinPenalty(1));

        assertThat(inheritance.cross(crop(5, 5), crop(5, 5))).isEqualTo(crop(5, 5));
    }

    private static Inheritance inheritance(GeneticsRules rules) {
        return new Inheritance(rules, new SplittableRandom(42));
    }

    /** A ewe lamb of these parents, for traits that don't depend on sex. */
    private static Genome lamb(Inheritance inheritance, Genome mother, Genome father, Kinship kinship) {
        return inheritance.childOf(SHEEP, mother, father, Sex.FEMALE, kinship);
    }

    private static Genome size(int first, int second) {
        return Genome.builder().trait(Trait.SIZE, GenePair.of(first, second)).build();
    }

    private static Genome carrying(int copies) {
        return size(3, 3).toBuilder().rareTrait("golden_fleece", copies).build();
    }

    /** A crop's genes, with both copies of yield at one grade and both of growth at the other. */
    private static Genome crop(int yield, int growth) {
        return Genome.builder()
                .trait(Trait.YIELD, GenePair.of(yield, yield))
                .trait(Trait.GROWTH, GenePair.of(growth, growth))
                .build();
    }

    private static GenePair sizeOf(Genome genome) {
        return genome.gene(Trait.SIZE).orElseThrow();
    }
}
