package com.huskydreaming.husbandry.core.service.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class EffectRulesTest {

    private static final EffectRules RULES = EffectRules.DEFAULT;

    @Test
    void threeStarsIsVanilla() {
        assertThat(RULES.size(3)).isEqualTo(1.0);
        assertThat(RULES.extraProduce(3)).isZero();
        assertThat(RULES.eggTime(3)).isEqualTo(1.0);
        assertThat(RULES.breedingCooldown(3)).isEqualTo(1.0);
        assertThat(RULES.dryMilkChance(3)).isZero();
        assertThat(RULES.extraMilkChance(3)).isZero();
    }

    @Test
    void everyStarIsBetterThanTheOneBelow() {
        IntStream.rangeClosed(2, 5).forEach(grade -> {
            assertThat(RULES.size(grade)).isGreaterThan(RULES.size(grade - 1));
            assertThat(RULES.extraProduce(grade)).isGreaterThan(RULES.extraProduce(grade - 1));
            assertThat(RULES.eggTime(grade)).isLessThan(RULES.eggTime(grade - 1));
            assertThat(RULES.breedingCooldown(grade)).isLessThan(RULES.breedingCooldown(grade - 1));
        });
    }

    @Test
    void theBiggestCowStillFitsThroughAOneBlockGap() {
        double cowWidth = 0.9;

        assertThat(cowWidth * RULES.size(5)).isLessThan(1.0);
    }

    @Test
    void milkIsEitherSometimesDryOrSometimesExtraNeverBoth() {
        IntStream.rangeClosed(1, 5).forEach(grade ->
                assertThat(RULES.dryMilkChance(grade) == 0 || RULES.extraMilkChance(grade) == 0).isTrue());
    }

    @Test
    void everyListNeedsOneValueForEachGrade() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> RULES.withSizes(List.of(1.0, 1.0)))
                .withMessageContaining("sizes needs one value for each of the 5 grades");
    }

    @Test
    void sizesAndTimesMustBeAboveZero() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withEggTimes(List.of(1.0, 1.0, 0.0, 1.0, 1.0)));
    }

    @Test
    void chancesMustBeFromZeroToOne() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> RULES.withDryMilkChances(List.of(1.5, 0.0, 0.0, 0.0, 0.0)));
    }

    @Test
    void gradesOutsideOneToFiveAreRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.size(0));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.size(6));
    }
}
