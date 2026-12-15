package com.huskydreaming.husbandry.core.repository.holder;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

class HolderMoodRepositoryTest {

    private final HolderMoodRepository repository = new HolderMoodRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));
    private final MemoryHolder animal = new MemoryHolder(UUID.randomUUID());

    @Test
    void anAnimalWhoseMoodNeverChangedIsCalm() {
        assertThat(repository.find(animal)).isEqualTo(Mood.CALM);
    }

    @Test
    void findsAChangedMood() {
        repository.save(animal, new Mood(63));

        assertThat(repository.find(animal)).isEqualTo(new Mood(63));
    }

    @Test
    void aCalmMoodIsNotStored() {
        repository.save(animal, new Mood(63));

        repository.save(animal, Mood.CALM);

        assertThat(animal.trees()).isEmpty();
    }

    @Test
    void damagedMoodDataCountsAsCalm() {
        animal.damage();

        assertThat(repository.find(animal)).isEqualTo(Mood.CALM);
    }
}
