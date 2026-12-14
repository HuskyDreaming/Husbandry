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
    private final MemoryHolder farmland = new MemoryHolder(UUID.randomUUID());

    @Test
    void farmlandNobodyHarvestedHasUntouchedSoil() {
        assertThat(repository.find(farmland)).isEqualTo(SoilPatch.UNTOUCHED);
    }

    @Test
    void findsFarmedSoil() {
        var farmed = new SoilPatch(60, "wheat", 24_000);

        repository.save(farmland, farmed);

        assertThat(repository.find(farmland)).isEqualTo(farmed);
    }

    @Test
    void richSoilStillRemembersItsLastCrop() {
        var rested = new SoilPatch(SoilPatch.MAX_FERTILITY, "wheat", 24_000);

        repository.save(farmland, rested);

        assertThat(repository.find(farmland)).isEqualTo(rested);
    }

    @Test
    void untouchedSoilIsNotStored() {
        repository.save(farmland, new SoilPatch(60, "wheat", 24_000));

        repository.save(farmland, SoilPatch.UNTOUCHED.withUpdatedAt(48_000));

        assertThat(farmland.trees()).isEmpty();
    }

    @Test
    void damagedSoilDataCountsAsUntouched() {
        farmland.damage();

        assertThat(repository.find(farmland)).isEqualTo(SoilPatch.UNTOUCHED);
    }
}
