package com.huskydreaming.husbandry.core.service.crop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;

class CropRulesTest {

    private static final int VANILLA_GRADE = 3;

    @Test
    void aThreeStarCropGrowsAndGivesAsInVanilla() {
        assertThat(CropRules.DEFAULT.harvest(VANILLA_GRADE)).isEqualTo(1.0);
        assertThat(CropRules.DEFAULT.growthSpeed(VANILLA_GRADE)).isEqualTo(1.0);
    }

    @Test
    void moreStarsAlwaysMeanMore() {
        for (int grade = 1; grade < 5; grade++) {
            assertThat(CropRules.DEFAULT.harvest(grade + 1)).isGreaterThan(CropRules.DEFAULT.harvest(grade));
            assertThat(CropRules.DEFAULT.growthSpeed(grade + 1)).isGreaterThan(CropRules.DEFAULT.growthSpeed(grade));
        }
    }

    @Test
    void everyGradeNeedsAValueAboveZero() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> CropRules.DEFAULT.withHarvests(List.of(1.0, 1.0, 1.0, 1.0)))
                .withMessageContaining("harvests");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> CropRules.DEFAULT.withGrowthSpeeds(List.of(0.0, 1.0, 1.0, 1.0, 1.0)))
                .withMessageContaining("growthSpeeds");
    }

    @Test
    void aGradeIsFromOneToFive() {
        assertThatIllegalArgumentException().isThrownBy(() -> CropRules.DEFAULT.harvest(0));
        assertThatIllegalArgumentException().isThrownBy(() -> CropRules.DEFAULT.growthSpeed(6));
    }
}
