package com.huskydreaming.husbandry.core.genetics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.huskydreaming.husbandry.core.rule.InvalidRuleException;
import org.junit.jupiter.api.Test;

class GeneticsRulesTest {

    private static final GeneticsRules RULES = GeneticsRules.DEFAULT;

    @Test
    void everyChanceIsCheckedUnderItsOwnName() {
        assertThat(rule(() -> RULES.withMutationChance(2))).isEqualTo("mutationChance");
        assertThat(rule(() -> RULES.withCloseKinPenalty(2))).isEqualTo("closeKinPenalty");
        assertThat(rule(() -> RULES.withDistantKinPenalty(-1))).isEqualTo("distantKinPenalty");
        assertThat(rule(() -> RULES.withFounderCarrierChance(-1))).isEqualTo("founderCarrierChance");
    }

    @Test
    void chancesOfNeverAndAlwaysAreFine() {
        assertThat(RULES.withMutationChance(0).withCloseKinPenalty(1).mutationChance()).isZero();
    }

    private static String rule(Runnable change) {
        return catchThrowableOfType(InvalidRuleException.class, change::run).rule();
    }
}
