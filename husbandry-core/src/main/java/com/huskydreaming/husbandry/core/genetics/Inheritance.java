package com.huskydreaming.husbandry.core.genetics;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import java.util.EnumSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.random.RandomGenerator;
import lombok.RequiredArgsConstructor;

/**
 * Passes genes from parents to their young, and rolls genes for founders.
 *
 * <p>Each parent passes on one of its two copies of every gene, picked at random. So a strong copy hidden behind a weak
 * one can turn up again in the young, and two parents that are strong in both copies always have strong young.
 *
 * <p>A rare trait is recessive: it only shows in an animal with two copies, one from each parent. Two carriers have
 * young that show it about one time in four.
 */
@RequiredArgsConstructor
public final class Inheritance {

    /** How likely a founder's gene copy is to be each grade, from 1 to 5. Most founders are average; few are great. */
    private static final int[] FOUNDER_GRADE_WEIGHTS = {15, 30, 35, 15, 5};
    private static final int FOUNDER_GRADE_TOTAL = 100;

    private final GeneticsRules rules;
    private final RandomGenerator random;

    /** Random genes for an animal with no known parents. A founder may carry the rare trait, but never shows it. */
    public Genome founder(Species species) {
        var genome = Genome.builder();
        for (var trait : Species.TRAITS) {
            genome.trait(trait, GenePair.of(founderCopy(), founderCopy()));
        }
        if (chance(rules.founderCarrierChance())) {
            genome.rareTrait(species.rareTrait(), Genome.CARRIER);
        }
        return genome.build();
    }

    /**
     * Genes for the young of these parents. A trait only one parent has gets a founder's copy from the other, so data
     * saved before a trait existed still breeds.
     */
    public Genome childOf(Genome mother, Genome father, Kinship kinship) {
        var kinPenalty = switch (kinship) {
            case NONE -> 0.0;
            case DISTANT -> rules.distantKinPenalty();
            case CLOSE -> rules.closeKinPenalty();
        };
        var child = Genome.builder();
        for (var trait : traitsOf(mother, father)) {
            child.trait(trait, GenePair.of(inherit(mother, trait, kinPenalty), inherit(father, trait, kinPenalty)));
        }
        for (var rareTrait : rareTraitsOf(mother, father)) {
            int copies = passRareCopy(mother.copiesOf(rareTrait)) + passRareCopy(father.copiesOf(rareTrait));
            if (copies > 0) {
                child.rareTrait(rareTrait, copies);
            }
        }
        return child.build();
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

    /** One copy from a parent with this many copies: never with none, half the time with one, always with two. */
    private int passRareCopy(int copies) {
        return switch (copies) {
            case 0 -> 0;
            case Genome.CARRIER -> random.nextBoolean() ? 1 : 0;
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

    private static Set<Trait> traitsOf(Genome mother, Genome father) {
        var traits = EnumSet.noneOf(Trait.class);
        traits.addAll(mother.traits().keySet());
        traits.addAll(father.traits().keySet());
        return traits;
    }

    private static Set<String> rareTraitsOf(Genome mother, Genome father) {
        var rareTraits = new TreeSet<>(mother.rareTraits().keySet());
        rareTraits.addAll(father.rareTraits().keySet());
        return rareTraits;
    }
}
