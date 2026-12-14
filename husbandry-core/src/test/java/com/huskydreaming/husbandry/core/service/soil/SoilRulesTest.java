package com.huskydreaming.husbandry.core.service.soil;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;

class SoilRulesTest {

    private static final SoilRules RULES = SoilRules.DEFAULT;

    @Test
    void soilRecoversAPointEveryFifthOfADay() {
        assertThat(RULES.ticksPerPoint()).isEqualTo(SoilRules.TICKS_PER_DAY / 5);
    }

    @Test
    void onlyRichSoilGivesTheWholeHarvest() {
        assertThat(RULES.harvest(5)).isEqualTo(1.0);
        assertThat(RULES.harvest(4)).isEqualTo(0.9);
        assertThat(RULES.harvest(1)).isEqualTo(0.5);
    }

    @Test
    void wearAndBoneMealCantBeNegative() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withSameCropWear(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withOtherCropWear(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withBoneMeal(-1));
    }

    @Test
    void soilRecoversAtLeastAPointADayAndAtMostOneATick() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withRecoveryPerDay(0));
        assertThatIllegalArgumentException().isThrownBy(
                () -> RULES.withRecoveryPerDay((int) SoilRules.TICKS_PER_DAY + 1));
    }

    @Test
    void everyGradeNeedsAHarvest() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withHarvests(List.of(1.0)));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withHarvests(List.of(0.0, 0.5, 0.8, 0.9, 1.0)));
    }
}
