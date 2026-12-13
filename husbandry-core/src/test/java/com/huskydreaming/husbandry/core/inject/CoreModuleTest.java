package com.huskydreaming.husbandry.core.inject;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Stage;
import com.huskydreaming.husbandry.core.Platform;
import com.huskydreaming.husbandry.core.repository.CropStrainRepository;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.core.repository.StudbookRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderCropStrainRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderLivestockRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderSoilRepository;
import com.huskydreaming.husbandry.core.repository.sql.Database;
import com.huskydreaming.husbandry.core.repository.sql.SqliteStudbookRepository;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.helpers.NOPLogger;

class CoreModuleTest {

    @TempDir
    Path folder;

    private Injector injector;

    @AfterEach
    void closeDatabase() {
        injector.getInstance(Database.class).close();
    }

    @Test
    void bindsEveryRepositoryOnceThePlatformIsBound() {
        injector = Guice.createInjector(Stage.PRODUCTION, new CoreModule(),
                binder -> binder.bind(Platform.class).toInstance(new TestPlatform(folder, NOPLogger.NOP_LOGGER)));

        assertThat(injector.getInstance(LivestockRepository.class)).isInstanceOf(HolderLivestockRepository.class);
        assertThat(injector.getInstance(CropStrainRepository.class)).isInstanceOf(HolderCropStrainRepository.class);
        assertThat(injector.getInstance(SoilRepository.class)).isInstanceOf(HolderSoilRepository.class);
        assertThat(injector.getInstance(StudbookRepository.class)).isInstanceOf(SqliteStudbookRepository.class);
        assertThat(injector.getInstance(StudbookRepository.class)).isSameAs(injector.getInstance(StudbookRepository.class));
        assertThat(folder.resolve(CoreModule.DATABASE_FILE)).exists();
    }
}
