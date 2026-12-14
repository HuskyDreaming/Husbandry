package com.huskydreaming.husbandry.core.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class RuleChecksTest {

    private static final String RULE = "someRule";

    @Test
    void aChanceRunsFromNeverToAlways() {
        assertThatCode(() -> RuleChecks.chance(0, RULE)).doesNotThrowAnyException();
        assertThatCode(() -> RuleChecks.chance(1, RULE)).doesNotThrowAnyException();

        assertThat(problem(() -> RuleChecks.chance(1.5, RULE))).isEqualTo("must be from 0 to 1, but was 1.5");
        assertThat(problem(() -> RuleChecks.chance(-0.1, RULE))).isEqualTo("must be from 0 to 1, but was -0.1");
        assertThat(problem(() -> RuleChecks.chance(Double.NaN, RULE))).isEqualTo("must be from 0 to 1, but was NaN");
    }

    @Test
    void anAmountCanBeNoneButNotLess() {
        assertThatCode(() -> RuleChecks.notNegative(0, RULE)).doesNotThrowAnyException();
        assertThatCode(() -> RuleChecks.notNegative(0.0, RULE)).doesNotThrowAnyException();

        assertThat(problem(() -> RuleChecks.notNegative(-1, RULE))).isEqualTo("can't be below 0, but was -1");
        assertThat(problem(() -> RuleChecks.notNegative(-0.5, RULE))).isEqualTo("can't be below 0, but was -0.5");
    }

    @Test
    void someMeansAtLeastOne() {
        assertThatCode(() -> RuleChecks.atLeastOne(1, RULE)).doesNotThrowAnyException();

        assertThat(problem(() -> RuleChecks.atLeastOne(0, RULE))).isEqualTo("must be at least 1, but was 0");
    }

    @Test
    void anAmountCanBeEitherEndOfItsRange() {
        assertThatCode(() -> RuleChecks.between(1, 1, 10, RULE)).doesNotThrowAnyException();
        assertThatCode(() -> RuleChecks.between(10, 1, 10, RULE)).doesNotThrowAnyException();

        assertThat(problem(() -> RuleChecks.between(11, 1, 10, RULE))).isEqualTo("must be from 1 to 10, but was 11");
        assertThat(problem(() -> RuleChecks.between(0, 1, 10, RULE))).isEqualTo("must be from 1 to 10, but was 0");
    }

    @Test
    void aTimeMustTakeSomeTime() {
        assertThatCode(() -> RuleChecks.longerThanZero(Duration.ofSeconds(1), RULE)).doesNotThrowAnyException();

        assertThat(problem(() -> RuleChecks.longerThanZero(Duration.ZERO, RULE))).isEqualTo("must be longer than 0");
        assertThat(problem(() -> RuleChecks.longerThanZero(Duration.ofSeconds(-1), RULE)))
                .isEqualTo("must be longer than 0");
    }

    @Test
    void aMistakeNamesTheRuleAndItsProblemApartAndTogether() {
        var mistake = catchThrowableOfType(InvalidRuleException.class, () -> RuleChecks.atLeastOne(0, RULE));

        assertThat(mistake.rule()).isEqualTo(RULE);
        assertThat(mistake.problem()).isEqualTo("must be at least 1, but was 0");
        assertThat(mistake).hasMessage("someRule must be at least 1, but was 0").isInstanceOf(
                IllegalArgumentException.class);
    }

    private static String problem(Runnable check) {
        return catchThrowableOfType(InvalidRuleException.class, check::run).problem();
    }
}
