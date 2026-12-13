package com.huskydreaming.husbandry.core.repository.holder;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

class HolderSoilRepositoryTest {

    private final HolderSoilRepository repository = new HolderSoilRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));
    private final MemoryHolder chunk = new MemoryHolder(UUID.randomUUID());

    @Test
    void aChunkNobodyFarmedHasUntouchedSoil() {
        assertThat(repository.find(chunk)).isEqualTo(SoilPatch.UNTOUCHED);
    }

    @Test
    void findsFarmedSoil() {
        var farmed = new SoilPatch(60, "wheat");

        repository.save(chunk, farmed);

        assertThat(repository.find(chunk)).isEqualTo(farmed);
    }

    @Test
    void untouchedSoilIsNotStored() {
        repository.save(chunk, new SoilPatch(60, "wheat"));

        repository.save(chunk, SoilPatch.UNTOUCHED);

        assertThat(chunk.trees()).isEmpty();
    }

    @Test
    void damagedSoilDataCountsAsUntouched() {
        chunk.damage();

        assertThat(repository.find(chunk)).isEqualTo(SoilPatch.UNTOUCHED);
    }
}
