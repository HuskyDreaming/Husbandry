package com.huskydreaming.husbandry.api.model.crop;

import com.huskydreaming.husbandry.api.model.Identifiers;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import lombok.With;

/**
 * The genes of one line of crops. A strain travels with the seed item, is stored where the seed is planted, and is
 * passed on to the seeds harvested from that plant.
 *
 * @param crop the crop's block type, such as {@code wheat}
 */
@With
public record CropStrain(String crop, Genome genome) {

    /** The traits every crop has, each shown as 1 to 5 stars. Always in this order. */
    public static final Set<Trait> TRAITS = Collections.unmodifiableSet(EnumSet.of(Trait.YIELD, Trait.GROWTH));

    public CropStrain {
        Identifiers.require(crop, "Crop");
        Objects.requireNonNull(genome, "genome");
    }
}
