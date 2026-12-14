package com.huskydreaming.husbandry.core.service.ledger;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import java.util.Map;
import java.util.Objects;

/**
 * Everything the Farmer's Ledger shows about a planted crop. Players see star grades, never genes.
 *
 * @param crop   the crop's block type, such as {@code wheat}
 * @param grades each trait's grade, from {@value GenePair#MIN_GRADE} to {@value GenePair#MAX_GRADE} stars. Empty for a
 *               crop with no known strain, such as one a villager planted.
 * @param soil   the soil it grows in
 */
public record CropPage(String crop, Map<Trait, Integer> grades, SoilPage soil) {

    public CropPage {
        Objects.requireNonNull(crop, "crop");
        grades = Map.copyOf(grades);
        Objects.requireNonNull(soil, "soil");
    }

    /** Whether the crop has a strain Husbandry knows, and so grades to show. */
    public boolean knownStrain() {
        return !grades.isEmpty();
    }

    /** The trait's star grade, or 0 if the crop doesn't have the trait. */
    public int grade(Trait trait) {
        return grades.getOrDefault(trait, 0);
    }
}
