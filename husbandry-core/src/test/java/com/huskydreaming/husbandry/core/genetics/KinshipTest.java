package com.huskydreaming.husbandry.core.genetics;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import java.util.HashSet;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Uses the sample family: Grandmother × Grandfather had Daisy, and Daisy × Old Tom had Bramble. */
class KinshipTest {

    private static final Livestock GRANDMOTHER = Samples.founder(Samples.GRANDMOTHER);
    private static final Livestock GRANDFATHER = Samples.founder(Samples.GRANDFATHER);
    private static final Livestock OLD_TOM = Samples.founder(Samples.OLD_TOM);
    private static final Livestock DAISY = Samples.daisy();
    private static final Livestock BRAMBLE = Samples.bramble();

    @Test
    void unrelatedAnimalsAreNotKin() {
        assertKinship(GRANDMOTHER, OLD_TOM, Kinship.NONE);
    }

    @Test
    void parentAndChildAreCloseKin() {
        assertKinship(DAISY, BRAMBLE, Kinship.CLOSE);
    }

    @Test
    void siblingsAndHalfSiblingsAreCloseKin() {
        assertKinship(DAISY, childOf(GRANDMOTHER, GRANDFATHER), Kinship.CLOSE);
        assertKinship(DAISY, childOf(GRANDMOTHER, OLD_TOM), Kinship.CLOSE);
    }

    @Test
    void grandparentAndGrandchildAreDistantKin() {
        assertKinship(GRANDMOTHER, BRAMBLE, Kinship.DISTANT);
    }

    @Test
    void auntAndNieceAreDistantKin() {
        var aunt = childOf(GRANDMOTHER, GRANDFATHER);

        assertKinship(aunt, BRAMBLE, Kinship.DISTANT);
    }

    @Test
    void cousinsAreDistantKin() {
        var aunt = childOf(GRANDMOTHER, GRANDFATHER);
        var cousin = childOf(aunt, Samples.founder(UUID.randomUUID()));

        assertKinship(BRAMBLE, cousin, Kinship.DISTANT);
    }

    private static void assertKinship(Livestock first, Livestock second, Kinship expected) {
        assertThat(Kinship.between(first, second)).isEqualTo(expected);
        assertThat(Kinship.between(second, first)).isEqualTo(expected);
    }

    private static Livestock childOf(Livestock mother, Livestock father) {
        var grandparents = new HashSet<>(mother.origin().parents());
        grandparents.addAll(father.origin().parents());
        return Samples.founder(UUID.randomUUID()).toBuilder()
                .origin(new BredOrigin(mother.id(), father.id(), grandparents))
                .generation(Math.max(mother.generation(), father.generation()) + 1)
                .build();
    }
}
