package com.huskydreaming.husbandry.core.service.ledger;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * What the Farmer's Ledger shows about a block of farmland's soil: on the farmland's own page, and at the bottom of the
 * page of a crop growing in it.
 *
 * @param grade    the soil's grade, from {@value GenePair#MIN_GRADE} to {@value GenePair#MAX_GRADE} stars
 * @param lastCrop the crop most recently harvested there, such as {@code wheat}, or null if none has been
 */
public record SoilPage(int grade, @Nullable String lastCrop) {

    public Optional<String> findLastCrop() {
        return Optional.ofNullable(lastCrop);
    }
}
