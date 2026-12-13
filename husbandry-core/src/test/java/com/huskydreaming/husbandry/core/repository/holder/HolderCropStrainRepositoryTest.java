package com.huskydreaming.husbandry.core.repository.holder;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

class HolderCropStrainRepositoryTest {

    private final HolderCropStrainRepository repository =
            new HolderCropStrainRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));
    private final MemoryHolder seeds = new MemoryHolder(UUID.randomUUID());

    @Test
    void findsTheStrainThatWasSaved() {
        repository.save(seeds, Samples.wheat());

        assertThat(repository.find(seeds)).contains(Samples.wheat());
    }

    @Test
    void ordinarySeedsHaveNoStrain() {
        assertThat(repository.find(seeds)).isEmpty();
    }

    @Test
    void deleteRemovesTheStrain() {
        repository.save(seeds, Samples.wheat());

        repository.delete(seeds);

        assertThat(repository.find(seeds)).isEmpty();
    }
}
