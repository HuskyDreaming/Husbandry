package com.huskydreaming.husbandry.api.model.genetics;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SexTest {

    @Test
    void isFoundByItsId() {
        assertThat(Sex.FEMALE.id()).isEqualTo("female");
        assertThat(Sex.fromId("male")).contains(Sex.MALE);
        assertThat(Sex.fromId("MALE")).isEmpty();
    }

    @Test
    void mammalFemalesAndBirdMalesHaveTwoXOrZChromosomes() {
        assertThat(SexChromosomes.XY.copies(Sex.FEMALE)).isEqualTo(2);
        assertThat(SexChromosomes.XY.copies(Sex.MALE)).isEqualTo(1);
        assertThat(SexChromosomes.ZW.copies(Sex.MALE)).isEqualTo(2);
        assertThat(SexChromosomes.ZW.copies(Sex.FEMALE)).isEqualTo(1);
    }
}
