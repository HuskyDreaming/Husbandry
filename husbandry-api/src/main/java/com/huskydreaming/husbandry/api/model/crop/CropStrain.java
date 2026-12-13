package com.huskydreaming.husbandry.api.model.crop;

import com.huskydreaming.husbandry.api.model.Identifiers;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import java.util.Objects;
import lombok.With;

/**
 * The genes of one line of crops. A strain travels with the seed item, is stored where the seed is planted, and is
 * passed on to the seeds harvested from that plant.
 *
 * @param crop the crop's block type, such as {@code wheat}
 */
@With
public record CropStrain(String crop, Genome genome) {

    public CropStrain {
        Identifiers.require(crop, "Crop");
        Objects.requireNonNull(genome, "genome");
    }
}
