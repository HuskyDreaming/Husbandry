package com.huskydreaming.husbandry.core.format;

import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesIds;
import java.util.UUID;
import lombok.experimental.UtilityClass;

/**
 * The sex of an animal saved before Husbandry 0.6.0, when animals had none. It is worked out from what was saved, so
 * the animal and its studbook entry always agree on it, and it never has to be written back.
 *
 * <p>Most animals get it from their id, which is random, so half come out female. An animal that carries a rare trait
 * is given the sex with two X or Z chromosomes, so a hidden trait stays hidden and its Ledger page doesn't change.
 */
@UtilityClass
public class LegacySex {

    /** The bit of an id that decides the sex: random in every id the game gives an animal. */
    private static final long SEX_BIT = 1;

    public static Sex of(UUID id, String species, Genome genome) {
        if (!genome.rareTraits().isEmpty()) {
            // Chickens were the only birds when sexes came in: roosters are the ones with two Z chromosomes.
            return species.equals(SpeciesIds.CHICKEN) ? Sex.MALE : Sex.FEMALE;
        }
        return (id.getLeastSignificantBits() & SEX_BIT) == 0 ? Sex.FEMALE : Sex.MALE;
    }
}
