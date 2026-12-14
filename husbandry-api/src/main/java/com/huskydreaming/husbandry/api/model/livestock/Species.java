package com.huskydreaming.husbandry.api.model.livestock;

import com.huskydreaming.husbandry.api.model.Identifiers;
import com.huskydreaming.husbandry.api.model.genetics.SexChromosomes;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * A kind of animal Husbandry keeps, such as sheep.
 *
 * @param id          the entity type, such as {@code sheep}
 * @param rareTrait   the one rare trait this species can inherit, such as {@code golden_fleece}. It is on the X or Z
 *                    chromosome, so it shows sooner in one sex than the other.
 * @param chromosomes how the species' sex is set: XY for mammals, ZW for birds
 */
public record Species(String id, String rareTrait, SexChromosomes chromosomes) {

    /** The traits every species has, each shown as 1 to 5 stars. Always in this order. */
    public static final Set<Trait> TRAITS =
            Collections.unmodifiableSet(EnumSet.of(Trait.SIZE, Trait.YIELD, Trait.FERTILITY));

    public Species {
        Identifiers.require(id, "Species id");
        Identifiers.require(rareTrait, "Rare trait id");
        Objects.requireNonNull(chromosomes, "chromosomes");
    }
}
