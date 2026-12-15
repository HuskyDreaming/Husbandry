package com.huskydreaming.husbandry.api.model.mood;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import org.junit.jupiter.api.Test;

class MoodTest {

    @Test
    void everyAnimalStartsOutCalm() {
        assertThat(Mood.CALM.level()).isEqualTo(50);
        assertThat(Mood.CALM.feeling()).isEqualTo(Feeling.CALM);
        assertThat(Mood.CALM.calm()).isTrue();
        assertThat(new Mood(51).calm()).isFalse();
    }

    @Test
    void eachFeelingCoversAFifthOfTheLevels() {
        assertThat(new Mood(0).feeling()).isEqualTo(Feeling.MISERABLE);
        assertThat(new Mood(19).feeling()).isEqualTo(Feeling.MISERABLE);
        assertThat(new Mood(20).feeling()).isEqualTo(Feeling.UNHAPPY);
        assertThat(new Mood(40).feeling()).isEqualTo(Feeling.CALM);
        assertThat(new Mood(59).feeling()).isEqualTo(Feeling.CALM);
        assertThat(new Mood(60).feeling()).isEqualTo(Feeling.CONTENT);
        assertThat(new Mood(80).feeling()).isEqualTo(Feeling.HAPPY);
        assertThat(new Mood(100).feeling()).isEqualTo(Feeling.HAPPY);
    }

    @Test
    void aMoodStaysWithinItsLevels() {
        assertThat(new Mood(95).plus(10)).isEqualTo(new Mood(Mood.MAX_LEVEL));
        assertThat(new Mood(5).plus(-10)).isEqualTo(new Mood(Mood.MIN_LEVEL));
        assertThat(Mood.CALM.plus(Integer.MIN_VALUE)).isEqualTo(new Mood(Mood.MIN_LEVEL));
        assertThatIllegalArgumentException().isThrownBy(() -> new Mood(-1));
        assertThatIllegalArgumentException().isThrownBy(() -> new Mood(101));
    }

    @Test
    void thereIsAFeelingForEachGrade() {
        assertThat(Feeling.values()).hasSize(GenePair.MAX_GRADE - GenePair.MIN_GRADE + 1);
        assertThat(Feeling.MISERABLE.grade()).isEqualTo(GenePair.MIN_GRADE);
        assertThat(Feeling.HAPPY.grade()).isEqualTo(GenePair.MAX_GRADE);
        assertThat(Feeling.CONTENT.id()).isEqualTo("content");
    }
}
