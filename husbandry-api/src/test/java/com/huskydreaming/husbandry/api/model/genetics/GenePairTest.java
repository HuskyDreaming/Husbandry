package com.huskydreaming.husbandry.api.model.genetics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GenePairTest {

    @ParameterizedTest(name = "{0}/{1} shows as {2} stars")
    @CsvSource({"5,3,4", "4,2,3", "1,2,2", "1,1,1", "5,5,5"})
    void gradeIsTheAverageRoundedUp(int first, int second, int stars) {
        assertThat(GenePair.of(first, second).grade()).isEqualTo(stars);
    }

    @Test
    void rejectsCopiesOutsideOneToFive() {
        assertThatIllegalArgumentException().isThrownBy(() -> GenePair.of(0, 3));
        assertThatIllegalArgumentException().isThrownBy(() -> GenePair.of(3, 6));
    }
}
