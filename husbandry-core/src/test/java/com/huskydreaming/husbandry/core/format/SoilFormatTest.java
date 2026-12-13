package com.huskydreaming.husbandry.core.format;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import org.junit.jupiter.api.Test;

class SoilFormatTest {

    @Test
    void readsBackFarmedSoil() {
        var farmed = new SoilPatch(60, "wheat");

        assertThat(SoilFormat.read(SoilFormat.write(farmed))).isEqualTo(farmed);
    }

    @Test
    void leavesOutTheLastCropUntilThereIsOne() {
        var neverHarvested = new SoilPatch(80, null);

        assertThat(SoilFormat.write(neverHarvested).has("last_crop")).isFalse();
        assertThat(SoilFormat.read(SoilFormat.write(neverHarvested))).isEqualTo(neverHarvested);
    }
}
