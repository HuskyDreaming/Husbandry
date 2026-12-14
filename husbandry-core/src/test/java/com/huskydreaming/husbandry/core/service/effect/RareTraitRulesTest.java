package com.huskydreaming.husbandry.core.service.effect;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class RareTraitRulesTest {

    @Test
    void theDefaultsAreValid() {
        assertThatNoException().isThrownBy(() -> RareTraitRules.DEFAULT.withChicks(2));
    }

    @Test
    void refusesRulesThatCantWork() {
        var rules = RareTraitRules.DEFAULT;

        assertThatIllegalArgumentException().isThrownBy(() -> rules.withGoldenFleeceChance(1.5));
        assertThatIllegalArgumentException().isThrownBy(() -> rules.withHatchChance(-0.1));
        assertThatIllegalArgumentException().isThrownBy(() -> rules.withGoldNuggets(0));
        assertThatIllegalArgumentException().isThrownBy(() -> rules.withDigInterval(Duration.ZERO));
        assertThatIllegalArgumentException().isThrownBy(() -> rules.withRichMilkSaturation(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> rules.withTreasureChance(Double.NaN));
    }
}
