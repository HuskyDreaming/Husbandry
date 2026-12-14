package com.huskydreaming.husbandry.core.genetics;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.SexChromosomes;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import java.util.EnumSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.random.RandomGenerator;
import lombok.RequiredArgsConstructor;

/**
 * Passes genes from parents to their young and from crops to their seeds, and rolls genes for founders and new crop
 * strains.
 *
 * <p>Each parent passes on one of its two copies of every gene, picked at random. So a strong copy hidden behind a weak
 * one can turn up again in the young, and two parents that are strong in both copies always have strong young.
 *
 * <p>A rare trait is on the X or Z chromosome (see {@link SexChromosomes}). Every young gets one of the X or Z
 * chromosomes of the parent that has two. Young of the sex with two also get the other parent's only one, while young
 * of the sex with one get its Y or W instead. So a mammal mother that carries the trait has sons that show it half the
 * time, and daughters that only show it when their father shows it too.
 */
@RequiredArgsConstructor
public final class Inheritance {

    /** How likely a founder's gene copy is to be each grade, from 1 to 5. Most founders are average; few are great. */
    private static final int[] FOUNDER_GRADE_WEIGHTS = {15, 30, 35, 15, 5};
    private static final int FOUNDER_GRADE_TOTAL = 100;
    /** Crops have no family, so crossing them never costs a grade. */
    private static final double NO_KIN_PENALTY = 0.0;

    private final GeneticsRules rules;
    private final RandomGenerator random;

    /** A sex for a newborn or a founder: female half the time and male the other half. */
    public Sex sex() {
        return random.nextBoolean() ? Sex.FEMALE : Sex.MALE;
    }

    /**
     * Random genes for an animal with no known parents. A founder may carry the rare trait, but never shows it, so only
     * founders of the sex with two X or Z chromosomes can carry it.
     */
    public Genome founder(Species species, Sex sex) {
        var genome = Genome.builder();
        for (var trait : Species.TRAITS) {
            genome.trait(trait, GenePair.of(founderCopy(), founderCopy()));
        }
        if (species.chromosomes().copies(sex) == 2 && chance(rules.founderCarrierChance())) {
            genome.rareTrait(species.rareTrait(), Genome.ONE_COPY);
        }
        return genome.build();
    }

    /**
     * Genes for the young of these parents, which is of this sex. A trait only one parent has gets a founder's copy
     * from the other, so data saved before a trait existed still breeds.
     */
    public Genome childOf(Species species, Genome mother, Genome father, Sex sex, Kinship kinship) {
        var kinPenalty = switch (kinship) {
            case NONE -> NO_KIN_PENALTY;
            case DISTANT -> rules.distantKinPenalty();
            case CLOSE -> rules.closeKinPenalty();
        };
        var child = Genome.builder();
        for (var trait : traitsOf(mother, father)) {
            child.trait(trait, GenePair.of(inherit(mother, trait, kinPenalty), inherit(father, trait, kinPenalty)));
        }
        var chromosomes = species.chromosomes();
        boolean motherHasTwo = chromosomes.copies(Sex.FEMALE) == 2;
        var withTwo = motherHasTwo ? mother : father;
        var withOne = motherHasTwo ? father : mother;
        for (var rareTrait : rareTraitsOf(mother, father)) {
            int copies = passRareCopy(withTwo.copiesOf(rareTrait));
            if (chromosomes.copies(sex) == 2) {
                // The other parent's only X or Z, which carries the trait or doesn't: one copy at most.
                copies += Math.min(withOne.copiesOf(rareTrait), 1);
            }
            if (copies > 0) {
                child.rareTrait(rareTrait, copies);
            }
        }
        return child.build();
    }

    /** Random genes for a crop strain nobody bred, such as the crop first planted from a stack of ordinary seeds. */
    public Genome founderStrain() {
        var genome = Genome.builder();
        for (var trait : CropStrain.TRAITS) {
            genome.trait(trait, GenePair.of(founderCopy(), founderCopy()));
        }
        return genome.build();
    }

    /**
     * Genes for the seeds of a crop that a crop of another strain pollinated. As with an animal's young, the seeds get
     * one copy of each gene from each plant, and now and then a copy shifts a grade.
     */
    public Genome cross(Genome plant, Genome pollen) {
        var seeds = Genome.builder();
        for (var trait : traitsOf(plant, pollen)) {
            seeds.trait(trait, GenePair.of(inherit(plant, trait, NO_KIN_PENALTY), inherit(pollen, trait, NO_KIN_PENALTY)));
        }
        return seeds.build();
    }

    private int inherit(Genome parent, Trait trait, double kinPenalty) {
        int copy = parent.gene(trait)
                .map(gene -> random.nextBoolean() ? gene.first() : gene.second())
                .orElseGet(this::founderCopy);
        if (chance(rules.mutationChance())) {
            copy += random.nextBoolean() ? 1 : -1;
        }
        if (chance(kinPenalty)) {
            copy--;
        }
        return Math.clamp(copy, GenePair.MIN_GRADE, GenePair.MAX_GRADE);
    }

    /** One of two X or Z chromosomes, from a parent with this many copies on them: none, one or both. */
    private int passRareCopy(int copies) {
        return switch (copies) {
            case 0 -> 0;
            case Genome.ONE_COPY -> random.nextBoolean() ? 1 : 0;
            default -> 1;
        };
    }

    private int founderCopy() {
        int roll = random.nextInt(FOUNDER_GRADE_TOTAL);
        for (int index = 0; index < FOUNDER_GRADE_WEIGHTS.length; index++) {
            roll -= FOUNDER_GRADE_WEIGHTS[index];
            if (roll < 0) {
                return GenePair.MIN_GRADE + index;
            }
        }
        return GenePair.MAX_GRADE;
    }

    private boolean chance(double chance) {
        return chance > 0 && random.nextDouble() < chance;
    }

    // Both sets are sorted, so a seeded random always gives the same genes.

    private static Set<Trait> traitsOf(Genome first, Genome second) {
        var traits = EnumSet.noneOf(Trait.class);
        traits.addAll(first.traits().keySet());
        traits.addAll(second.traits().keySet());
        return traits;
    }

    private static Set<String> rareTraitsOf(Genome mother, Genome father) {
        var rareTraits = new TreeSet<>(mother.rareTraits().keySet());
        rareTraits.addAll(father.rareTraits().keySet());
        return rareTraits;
    }
}
