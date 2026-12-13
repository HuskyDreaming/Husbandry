package com.huskydreaming.husbandry.core.genetics;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import com.huskydreaming.husbandry.core.TestCores;
import java.util.HashSet;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/** Inheritance with seeded randomness, so the counts below are the same on every run. */
class InheritanceTest {

    private static final Species SHEEP = new Species("sheep", "golden_fleece");
    private static final int LITTERS = 4000;

    @Test
    void youngGetOneCopyOfEachGeneFromEachParent() {
        var inheritance = inheritance(TestCores.NO_CHANCE);
        var fromMother = new HashSet<Integer>();

        for (int litter = 0; litter < 200; litter++) {
            var size = sizeOf(inheritance.childOf(size(5, 3), size(2, 2), Kinship.NONE));
            fromMother.add(size.first());
            assertThat(size.second()).isEqualTo(2);
        }

        assertThat(fromMother).containsExactlyInAnyOrder(5, 3);
    }

    @Test
    void parentsStrongInBothCopiesAlwaysHaveStrongYoung() {
        var inheritance = inheritance(TestCores.NO_CHANCE);

        for (int litter = 0; litter < 100; litter++) {
            assertThat(sizeOf(inheritance.childOf(size(5, 5), size(5, 5), Kinship.NONE))).isEqualTo(GenePair.of(5, 5));
        }
    }

    @Test
    void youngOfRelatedParentsLoseGrades() {
        var inheritance = inheritance(TestCores.NO_CHANCE.withCloseKinPenalty(1));

        assertThat(sizeOf(inheritance.childOf(size(5, 5), size(5, 5), Kinship.CLOSE))).isEqualTo(GenePair.of(4, 4));
        assertThat(sizeOf(inheritance.childOf(size(5, 5), size(5, 5), Kinship.NONE))).isEqualTo(GenePair.of(5, 5));
        assertThat(sizeOf(inheritance.childOf(size(1, 1), size(1, 1), Kinship.CLOSE))).isEqualTo(GenePair.of(1, 1));
    }

    @Test
    void aMutationMovesACopyOneGradeUpOrDown() {
        var inheritance = inheritance(TestCores.NO_CHANCE.withMutationChance(1));
        var copies = new HashSet<Integer>();

        for (int litter = 0; litter < 200; litter++) {
            var size = sizeOf(inheritance.childOf(size(3, 3), size(3, 3), Kinship.NONE));
            copies.add(size.first());
            copies.add(size.second());
        }

        assertThat(copies).containsExactlyInAnyOrder(2, 4);
    }

    @Test
    void aboutOneInFourYoungOfTwoCarriersShowTheRareTrait() {
        var inheritance = inheritance(TestCores.NO_CHANCE);
        var carrier = size(3, 3).toBuilder().rareTrait("golden_fleece", Genome.CARRIER).build();
        int shows = 0;
        int carries = 0;

        for (int litter = 0; litter < LITTERS; litter++) {
            var young = inheritance.childOf(carrier, carrier, Kinship.NONE);
            if (young.shows("golden_fleece")) {
                shows++;
            } else if (young.carries("golden_fleece")) {
                carries++;
            }
        }

        assertThat(shows / (double) LITTERS).isBetween(0.22, 0.28);
        assertThat(carries / (double) LITTERS).isBetween(0.47, 0.53);
    }

    @Test
    void aParentShowingTheRareTraitAlwaysPassesItOn() {
        var inheritance = inheritance(TestCores.NO_CHANCE);
        var shows = size(3, 3).toBuilder().rareTrait("golden_fleece", Genome.SHOWS).build();

        for (int litter = 0; litter < 100; litter++) {
            assertThat(inheritance.childOf(shows, size(3, 3), Kinship.NONE).copiesOf("golden_fleece"))
                    .isEqualTo(Genome.CARRIER);
        }
    }

    @Test
    void aTraitOnlyOneParentHasIsStillInherited() {
        var young = inheritance(TestCores.NO_CHANCE).childOf(size(4, 4), Genome.EMPTY, Kinship.NONE);

        assertThat(sizeOf(young).first()).isEqualTo(4);
    }

    @Test
    void foundersHaveEveryTraitAndCanCarryButNeverShowTheRareTrait() {
        var founder = inheritance(GeneticsRules.DEFAULT.withFounderCarrierChance(1)).founder(SHEEP);

        assertThat(founder.traits()).containsOnlyKeys(Trait.SIZE, Trait.YIELD, Trait.FERTILITY);
        assertThat(founder.copiesOf("golden_fleece")).isEqualTo(Genome.CARRIER);
    }

    @Test
    void mostFoundersAreAverageAndFewAreGreat() {
        var inheritance = inheritance(GeneticsRules.DEFAULT);
        int copies = 0;
        int fives = 0;
        long total = 0;

        for (int litter = 0; litter < LITTERS; litter++) {
            for (var gene : inheritance.founder(SHEEP).traits().values()) {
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

    private static Inheritance inheritance(GeneticsRules rules) {
        return new Inheritance(rules, new SplittableRandom(42));
    }

    private static Genome size(int first, int second) {
        return Genome.builder().trait(Trait.SIZE, GenePair.of(first, second)).build();
    }

    private static GenePair sizeOf(Genome genome) {
        return genome.gene(Trait.SIZE).orElseThrow();
    }
}
