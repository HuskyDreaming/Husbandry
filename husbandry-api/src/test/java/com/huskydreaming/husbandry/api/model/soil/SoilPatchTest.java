package com.huskydreaming.husbandry.api.model.soil;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class SoilPatchTest {

    @Test
    void untouchedSoilIsRichWithNoHistory() {
        assertThat(SoilPatch.UNTOUCHED.fertility()).isEqualTo(SoilPatch.MAX_FERTILITY);
        assertThat(SoilPatch.UNTOUCHED.findLastCrop()).isEmpty();
    }

    @Test
    void fertilityStaysBetweenZeroAndOneHundred() {
        assertThatIllegalArgumentException().isThrownBy(() -> SoilPatch.UNTOUCHED.withFertility(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> SoilPatch.UNTOUCHED.withFertility(101));
    }

    @Test
    void soilIsUntouchedOnlyWhileRichAndNeverHarvested() {
        assertThat(SoilPatch.UNTOUCHED.withUpdatedAt(24_000).untouched()).isTrue();
        assertThat(SoilPatch.UNTOUCHED.withFertility(99).untouched()).isFalse();
        assertThat(SoilPatch.UNTOUCHED.withLastCrop("wheat").untouched()).isFalse();
    }

    @Test
    void remembersTheLastCrop() {
        var farmed = SoilPatch.UNTOUCHED.withFertility(60).withLastCrop("wheat");

        assertThat(farmed.findLastCrop()).contains("wheat");
    }
}
