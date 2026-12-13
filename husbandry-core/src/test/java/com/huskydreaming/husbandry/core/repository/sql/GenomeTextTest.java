package com.huskydreaming.husbandry.core.repository.sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import org.junit.jupiter.api.Test;

class GenomeTextTest {

    @Test
    void writesShortReadableText() {
        assertThat(GenomeText.format(Samples.sheepGenome()))
                .isEqualTo("size=5/3,yield=4/2,fertility=5/5;golden_fleece=1");
    }

    @Test
    void readsBackWhatItWrote() {
        var genome = Samples.sheepGenome();

        assertThat(GenomeText.parse(GenomeText.format(genome))).isEqualTo(genome);
        assertThat(GenomeText.parse(GenomeText.format(Genome.EMPTY))).isEqualTo(Genome.EMPTY);
    }

    @Test
    void skipsTraitsThisVersionDoesntKnow() {
        assertThat(GenomeText.parse("size=5/3,shininess=1/2").traits()).containsOnlyKeys(Trait.SIZE);
    }

    @Test
    void rejectsText() {
        assertThatThrownBy(() -> GenomeText.parse("size=five/3")).isInstanceOf(CorruptDataException.class);
        assertThatThrownBy(() -> GenomeText.parse("size=5")).isInstanceOf(CorruptDataException.class);
        assertThatThrownBy(() -> GenomeText.parse("a;b;c")).isInstanceOf(CorruptDataException.class);
    }
}
