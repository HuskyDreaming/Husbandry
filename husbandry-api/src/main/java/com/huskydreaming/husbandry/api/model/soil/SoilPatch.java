package com.huskydreaming.husbandry.api.model.soil;

import com.huskydreaming.husbandry.api.model.Identifiers;
import java.util.Optional;
import lombok.With;
import org.jspecify.annotations.Nullable;

/**
 * The soil of one block of farmland. Harvests wear it out, and it recovers with time.
 *
 * @param fertility from {@value #MIN_FERTILITY} (worn out) to {@value #MAX_FERTILITY} (rich)
 * @param lastCrop  the crop most recently harvested here, or null if nothing has been harvested yet
 * @param updatedAt the game time, in ticks, its fertility was last brought up to date. It has been recovering since.
 */
@With
public record SoilPatch(int fertility, @Nullable String lastCrop, long updatedAt) {

    public static final int MIN_FERTILITY = 0;
    public static final int MAX_FERTILITY = 100;

    /** Soil nobody has farmed yet. */
    public static final SoilPatch UNTOUCHED = new SoilPatch(MAX_FERTILITY, null, 0);

    public SoilPatch {
        if (fertility < MIN_FERTILITY || fertility > MAX_FERTILITY) {
            throw new IllegalArgumentException(
                    "Fertility must be from " + MIN_FERTILITY + " to " + MAX_FERTILITY + ", but was " + fertility);
        }
        if (lastCrop != null) {
            Identifiers.require(lastCrop, "Last crop");
        }
    }

    public Optional<String> findLastCrop() {
        return Optional.ofNullable(lastCrop);
    }

    /** Whether nothing has been harvested here and the soil is as rich as it gets, so there is nothing to remember. */
    public boolean untouched() {
        return fertility == MAX_FERTILITY && lastCrop == null;
    }
}
