package com.huskydreaming.husbandry.core.format;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LegacySexTest {

    private static final UUID EVEN = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID ODD = UUID.fromString("00000000-0000-4000-8000-000000000003");

    @Test
    void comesFromTheAnimalsIdSoItIsAlwaysTheSame() {
        assertThat(LegacySex.of(EVEN, "sheep", Genome.EMPTY)).isEqualTo(Sex.FEMALE);
        assertThat(LegacySex.of(ODD, "sheep", Genome.EMPTY)).isEqualTo(Sex.MALE);
    }

    @Test
    void aboutHalfOfAllAnimalsAreFemale() {
        int females = 0;
        for (int animal = 0; animal < 4000; animal++) {
            females += LegacySex.of(UUID.randomUUID(), "cow", Genome.EMPTY) == Sex.FEMALE ? 1 : 0;
        }

        assertThat(females / 4000.0).isBetween(0.45, 0.55);
    }

    @Test
    void aCarrierGetsTheSexThatKeepsItsTraitHidden() {
        var carrier = Samples.sheepGenome();

        assertThat(LegacySex.of(ODD, "sheep", carrier)).isEqualTo(Sex.FEMALE);
        assertThat(LegacySex.of(EVEN, "chicken", carrier)).isEqualTo(Sex.MALE);
    }
}
