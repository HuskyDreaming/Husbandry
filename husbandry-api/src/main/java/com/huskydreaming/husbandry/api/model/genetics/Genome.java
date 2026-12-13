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
 * @param rareTraits how many copies of each rare trait's gene it carries, by rare trait id: {@value #CARRIER} means it
 *                   secretly carries the trait, {@value #SHOWS} means the trait shows. Rare traits it doesn't carry
 *                   are left out.
 */
@Builder(toBuilder = true)
public record Genome(@Singular Map<Trait, GenePair> traits, @Singular Map<String, Integer> rareTraits) {

    public static final int CARRIER = 1;
    public static final int SHOWS = 2;

    public static final Genome EMPTY = new Genome(Map.of(), Map.of());

    public Genome {
        traits = Map.copyOf(traits);
        rareTraits = Map.copyOf(rareTraits);
        rareTraits.forEach((id, copies) -> {
            Identifiers.require(id, "Rare trait id");
            if (copies != CARRIER && copies != SHOWS) {
                throw new IllegalArgumentException(
                        "Rare trait '" + id + "' must have " + CARRIER + " or " + SHOWS + " copies, but had " + copies);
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

    public boolean shows(String rareTrait) {
        return copiesOf(rareTrait) == SHOWS;
    }
}
