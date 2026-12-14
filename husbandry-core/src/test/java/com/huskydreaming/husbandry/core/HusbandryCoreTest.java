package com.huskydreaming.husbandry.core;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.core.storage.holder.MemoryHolder;
import java.nio.file.Path;
import com.huskydreaming.husbandry.api.model.Samples;
import java.util.UUID;
import java.util.concurrent.ForkJoinPool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.helpers.NOPLogger;

class HusbandryCoreTest {

    @TempDir
    Path folder;

    @Test
    void keepsTheDatabaseInThePlatformsDataFolder() {
        try (var _ = HusbandryCore.start(platform(), DatabaseSettings.DEFAULT, CoreSettings.DEFAULT)) {
            assertThat(folder.resolve(DatabaseSettings.DEFAULT.file())).exists();
        }
    }

    @Test
    void closingFinishesStudbookWritesSoTheyAreThereAfterARestart() {
        var sheep = new MemoryHolder(UUID.randomUUID());
        try (var core = HusbandryCore.start(platform(), DatabaseSettings.DEFAULT, CoreSettings.DEFAULT)) {
            core.livestock().add(sheep, Samples.founder(sheep.id()));
        }

        try (var core = HusbandryCore.start(platform(), DatabaseSettings.DEFAULT, CoreSettings.DEFAULT)) {
            assertThat(core.studbook().find(sheep.id()).join()).isPresent();
        }
    }

    private Platform platform() {
        return new TestPlatform(folder, NOPLogger.NOP_LOGGER, ForkJoinPool.commonPool());
    }
}
