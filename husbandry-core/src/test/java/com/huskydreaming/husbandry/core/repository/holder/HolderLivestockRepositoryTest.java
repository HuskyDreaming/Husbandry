package com.huskydreaming.husbandry.core.repository.holder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.core.format.LivestockFormat;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import com.huskydreaming.husbandry.core.storage.tree.IntValue;
import java.util.HashMap;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

class HolderLivestockRepositoryTest {

    private final HolderLivestockRepository repository = new HolderLivestockRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));
    private final MemoryHolder sheep = new MemoryHolder(Samples.BRAMBLE);

    @Test
    void findsWhatWasSaved() {
        repository.save(sheep, Samples.bramble());

        assertThat(repository.find(sheep)).contains(Samples.bramble());
    }

    @Test
    void anUntrackedAnimalHasNoData() {
        assertThat(repository.find(sheep)).isEmpty();
    }

    @Test
    void refusesToSaveOneAnimalsDataOnAnother() {
        var otherSheep = new MemoryHolder(UUID.randomUUID());

        assertThatIllegalArgumentException().isThrownBy(() -> repository.save(otherSheep, Samples.bramble()));
    }

    @Test
    void damagedDataIsTreatedAsMissingInsteadOfThrowing() {
        sheep.damage();

        assertThat(repository.find(sheep)).isEmpty();
    }

    @Test
    void dataFromANewerVersionIsTreatedAsMissing() {
        repository.save(sheep, Samples.bramble());
        var entries = new HashMap<>(sheep.trees().get(LivestockFormat.NAME).entries());
        entries.put("version", new IntValue(LivestockFormat.VERSION + 1));
        sheep.write(LivestockFormat.NAME, new DataTree(entries));

        assertThat(repository.find(sheep)).isEmpty();
    }

    @Test
    void deleteRemovesTheData() {
        repository.save(sheep, Samples.bramble());

        repository.delete(sheep);

        assertThat(repository.find(sheep)).isEmpty();
    }
}
