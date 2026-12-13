package com.huskydreaming.husbandry.core.format;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import org.junit.jupiter.api.Test;

class CropStrainFormatTest {

    @Test
    void readsBackAStrain() {
        var wheat = Samples.wheat();

        assertThat(CropStrainFormat.read(CropStrainFormat.write(wheat))).isEqualTo(wheat);
    }

    @Test
    void writesTheDesignedLayout() {
        var tree = CropStrainFormat.write(Samples.wheat());

        assertThat(tree.getString("crop")).isEqualTo("wheat");
        assertThat(tree.getTree("genome").getIntList("growth")).containsExactly(2, 3);
    }
}
