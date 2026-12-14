package com.huskydreaming.husbandry.api.model.livestock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.huskydreaming.husbandry.api.model.Samples;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LivestockTest {

    @Test
    void foundersAreGenerationZero() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Samples.founder(UUID.randomUUID()).toBuilder().generation(1).build());
    }

    @Test
    void bredAnimalsAreGenerationOneOrLater() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Samples.bramble().toBuilder().generation(0).build());
    }

    @Test
    void everyAnimalHasASex() {
        assertThatNullPointerException()
                .isThrownBy(() -> Samples.founder(UUID.randomUUID()).toBuilder().sex(null).build());
    }

    @Test
    void speciesMustBeAPlainId() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Samples.founder(UUID.randomUUID()).toBuilder().species("minecraft:sheep").build());
    }

    @Test
    void ancestorsAreParentsAndGrandparents() {
        assertThat(Samples.bramble().origin().ancestors())
                .containsExactlyInAnyOrder(Samples.DAISY, Samples.OLD_TOM, Samples.GRANDMOTHER, Samples.GRANDFATHER);
        assertThat(Origin.FOUNDER.ancestors()).isEmpty();
    }

    @Test
    void anAnimalCantBeBothParents() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new BredOrigin(Samples.DAISY, Samples.DAISY, Set.of()));
    }

    @Test
    void anAnimalHasAtMostFourGrandparents() {
        var five = Set.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new BredOrigin(Samples.DAISY, Samples.OLD_TOM, five));
    }
}
