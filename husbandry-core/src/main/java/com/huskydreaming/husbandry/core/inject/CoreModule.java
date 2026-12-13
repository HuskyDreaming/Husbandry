package com.huskydreaming.husbandry.core.inject;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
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
import jakarta.inject.Singleton;
import org.slf4j.Logger;

/**
 * Binds the parts of Husbandry that work the same on every platform. Each platform adds a module of its own, which
 * must bind {@link Platform}.
 */
public final class CoreModule extends AbstractModule {

    /** The database's file name, inside the platform's data folder. */
    public static final String DATABASE_FILE = "husbandry.db";

    @Override
    protected void configure() {
        bind(LivestockRepository.class).to(HolderLivestockRepository.class);
        bind(CropStrainRepository.class).to(HolderCropStrainRepository.class);
        bind(SoilRepository.class).to(HolderSoilRepository.class);
        bind(StudbookRepository.class).to(SqliteStudbookRepository.class);
    }

    @Provides
    @Singleton
    Logger logger(Platform platform) {
        return platform.logger();
    }

    @Provides
    @Singleton
    Database database(Platform platform) {
        return Database.open(platform.dataFolder().resolve(DATABASE_FILE));
    }
}
