package com.huskydreaming.husbandry.core.service.mood;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.huskydreaming.husbandry.api.model.mood.Feeling;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class MoodRulesTest {

    private static final MoodRules RULES = MoodRules.DEFAULT;

    @Test
    void aCalmAnimalGivesWhatItsStarsSay() {
        assertThat(RULES.yield(Feeling.CALM)).isEqualTo(1.0);
        assertThat(RULES.yield(Feeling.HAPPY)).isEqualTo(1.25);
        assertThat(RULES.yield(Feeling.MISERABLE)).isEqualTo(0.75);
    }

    @Test
    void onlyAMiserableAnimalRefusesToBreed() {
        assertThat(RULES.breedingChance(Feeling.MISERABLE)).isZero();
        assertThat(RULES.breedingChance(Feeling.UNHAPPY)).isEqualTo(1.0);
        assertThat(RULES.breedingChance(Feeling.HAPPY)).isEqualTo(1.0);
    }

    @Test
    void aMoodChangesBySomethingEachCheckButNoMoreThanItsWholeRange() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withChangePerCheck(0));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withChangePerCheck(101));
        assertThat(RULES.withChangePerCheck(100).changePerCheck()).isEqualTo(100);
    }

    @Test
    void animalsCrowdEachOtherFromNearbyOnly() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withCrowdingRadius(0));
        assertThatIllegalArgumentException().isThrownBy(
                () -> RULES.withCrowdingRadius(MoodRules.MAX_CROWDING_RADIUS + 1));
    }

    @Test
    void amountsCantBeNegative() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withHomeGround(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withOpenSky(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withComfortableNeighbours(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withCrowding(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withFedByHand(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withHurt(-1));
    }

    @Test
    void animalsLookAroundThemselvesEverySoOften() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withCheckInterval(Duration.ZERO));
    }

    @Test
    void everyFeelingNeedsAYieldAndABreedingChance() {
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withYields(List.of(1.0, 1.0)));
        assertThatIllegalArgumentException().isThrownBy(() -> RULES.withYields(List.of(0.0, 1.0, 1.0, 1.0, 1.0)));
        assertThatIllegalArgumentException().isThrownBy(
                () -> RULES.withBreedingChances(List.of(0.0, 1.0, 1.0, 1.0, 1.5)));
    }
}
