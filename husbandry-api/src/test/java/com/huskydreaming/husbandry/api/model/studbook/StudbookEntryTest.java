package com.huskydreaming.husbandry.api.model.studbook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.huskydreaming.husbandry.api.model.Samples;
import org.junit.jupiter.api.Test;

class StudbookEntryTest {

    @Test
    void aNewEntryIsAliveWithNoName() {
        var entry = StudbookEntry.of(Samples.daisy());

        assertThat(entry.isAlive()).isTrue();
        assertThat(entry.name()).isNull();
        assertThat(entry.id()).isEqualTo(Samples.DAISY);
    }

    @Test
    void dyingKeepsTheAnimalsRecord() {
        var alive = StudbookEntry.of(Samples.daisy()).withName("Daisy");
        var dead = alive.withStatus(new DeadStatus(Samples.BORN.plusSeconds(86_400), DeathCause.PLAYER));

        assertThat(dead.isAlive()).isFalse();
        assertThat(dead.animal()).isEqualTo(alive.animal());
        assertThat(dead.name()).isEqualTo("Daisy");
    }

    @Test
    void aNameCantBeBlank() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> StudbookEntry.of(Samples.daisy()).withName("  "));
    }
}
