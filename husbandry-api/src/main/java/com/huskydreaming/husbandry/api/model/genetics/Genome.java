package com.huskydreaming.husbandry.api.model.genetics;

import com.huskydreaming.husbandry.api.model.Identifiers;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import lombok.Builder;
import lombok.Singular;

/**
 * Every gene an animal or crop carries.
 *
 * @param traits     the graded traits players see as stars. A species only has the traits that apply to it.
 * @param rareTraits how many copies of each rare trait's gene it carries, by rare trait id: {@value #ONE_COPY} or
 *                   {@value #TWO_COPIES}. Rare traits it doesn't carry are left out. Whether a trait shows depends on
 *                   how many X or Z chromosomes the animal has, as {@link #shows} says.
 */
@Builder(toBuilder = true)
public record Genome(@Singular Map<Trait, GenePair> traits, @Singular Map<String, Integer> rareTraits) {

    public static final int ONE_COPY = 1;
    public static final int TWO_COPIES = 2;

    public static final Genome EMPTY = new Genome(Map.of(), Map.of());

    public Genome {
        traits = Map.copyOf(traits);
        rareTraits = Map.copyOf(rareTraits);
        rareTraits.forEach((id, copies) -> {
            Identifiers.require(id, "Rare trait id");
            if (copies != ONE_COPY && copies != TWO_COPIES) {
                throw new IllegalArgumentException("Rare trait '" + id + "' must have " + ONE_COPY + " or "
                        + TWO_COPIES + " copies, but had " + copies);
            }
        });
    }

    public Optional<GenePair> gene(Trait trait) {
        return Optional.ofNullable(traits.get(trait));
    }

    /** The star grade players see for a trait, or empty if this genome doesn't have that trait. */
    public OptionalInt grade(Trait trait) {
        var gene = traits.get(trait);
        return gene == null ? OptionalInt.empty() : OptionalInt.of(gene.grade());
    }

    public int copiesOf(String rareTrait) {
        return rareTraits.getOrDefault(rareTrait, 0);
    }

    /** Whether it has at least one copy, so it can pass the rare trait on even when the trait doesn't show. */
    public boolean carries(String rareTrait) {
        return copiesOf(rareTrait) > 0;
    }

    /**
     * Whether the rare trait shows in an animal with this many X or Z chromosomes, which is when every one of them
     * carries it. Otherwise an animal with a copy only carries the trait, hidden.
     *
     * @param chromosomes 1 or 2, as {@link SexChromosomes#copies} gives for the animal's sex
     */
    public boolean shows(String rareTrait, int chromosomes) {
        int copies = copiesOf(rareTrait);
        return copies > 0 && copies >= chromosomes;
    }
}
