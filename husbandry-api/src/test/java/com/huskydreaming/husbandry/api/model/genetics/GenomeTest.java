package com.huskydreaming.husbandry.api.model.genetics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huskydreaming.husbandry.api.model.Samples;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GenomeTest {

    @Test
    void gradesTraitsItHas() {
        var genome = Samples.sheepGenome();

        assertThat(genome.grade(Trait.SIZE)).hasValue(4);
        assertThat(genome.grade(Trait.YIELD)).hasValue(3);
        assertThat(genome.grade(Trait.GROWTH)).isEmpty();
    }

    @Test
    void aRareTraitShowsWhenEveryXOrZChromosomeCarriesIt() {
        var oneCopy = Samples.sheepGenome();
        var twoCopies = oneCopy.toBuilder().rareTrait("golden_fleece", Genome.TWO_COPIES).build();

        assertThat(oneCopy.carries("golden_fleece")).isTrue();
        assertThat(oneCopy.shows("golden_fleece", 2)).isFalse();
        assertThat(oneCopy.shows("golden_fleece", 1)).isTrue();
        assertThat(twoCopies.shows("golden_fleece", 2)).isTrue();
        assertThat(oneCopy.carries("albino")).isFalse();
        assertThat(oneCopy.shows("albino", 1)).isFalse();
    }

    @Test
    void rejectsImpossibleRareTraitCopies() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Genome.builder().rareTrait("golden_fleece", 3).build());
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Genome.builder().rareTrait("golden_fleece", 0).build());
    }

    @Test
    void rejectsRareTraitIdsPlatformsCantStore() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Genome.builder().rareTrait("Golden Fleece", 1).build());
    }

    @Test
    void cantBeChangedAfterItIsMade() {
        var traits = new HashMap<Trait, GenePair>();
        traits.put(Trait.SIZE, GenePair.of(3, 3));
        var genome = new Genome(traits, Map.of());

        traits.put(Trait.YIELD, GenePair.of(5, 5));

        assertThat(genome.traits()).containsOnlyKeys(Trait.SIZE);
        assertThatThrownBy(() -> genome.traits().clear()).isInstanceOf(UnsupportedOperationException.class);
    }
}
