package com.huskydreaming.husbandry.core;

import com.huskydreaming.husbandry.core.genetics.Inheritance;
import com.huskydreaming.husbandry.core.repository.CropStrainRepository;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderCropStrainRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderLivestockRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderSoilRepository;
import com.huskydreaming.husbandry.core.repository.sql.Database;
import com.huskydreaming.husbandry.core.repository.sql.SqliteStudbookRepository;
import com.huskydreaming.husbandry.core.service.breeding.BreedingService;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import com.huskydreaming.husbandry.core.service.studbook.StudbookService;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import java.util.concurrent.Executor;
import lombok.AccessLevel;
import lombok.Getter;
import org.slf4j.Logger;

/**
 * Everything in Husbandry that works the same on every platform, built and wired together.
 *
 * <p>This is the only place objects are wired. Every other class gets what it needs through its constructor, so the
 * compiler checks the wiring and no injection library is needed. A platform calls {@link #start(Platform)} when it
 * starts and {@link #close()} when it shuts down.
 */
@Getter
public final class HusbandryCore implements AutoCloseable {

    /** The database's file name, inside the platform's data folder. */
    public static final String DATABASE_FILE = "husbandry.db";

    @Getter(AccessLevel.NONE)
    private final Database database;
    private final CropStrainRepository cropStrains;
    private final SoilRepository soil;
    private final StudbookService studbook;
    private final LivestockService livestock;
    private final BreedingService breeding;

    /** @param background the platform's background scheduler, as {@link Platform#backgroundExecutor()} gives it */
    public HusbandryCore(Logger logger, Executor background, Database database, CoreSettings settings) {
        this.database = database;
        var decoder = new SafeDecoder(logger);
        var inheritance = new Inheritance(settings.genetics(), settings.random());

        cropStrains = new HolderCropStrainRepository(decoder);
        soil = new HolderSoilRepository(decoder);
        studbook = new StudbookService(new SqliteStudbookRepository(database, decoder), background, logger);
        livestock = new LivestockService(settings.species(), new HolderLivestockRepository(decoder), studbook,
                inheritance, settings.clock());
        breeding = new BreedingService(livestock, inheritance, settings.clock());
    }

    /**
     * Opens the database in the platform's data folder and builds everything with the default settings.
     *
     * @throws com.huskydreaming.husbandry.core.repository.sql.DataAccessException if the database can't be opened.
     *         Better to stop the platform from starting than to fail in the middle of play.
     */
    public static HusbandryCore start(Platform platform) {
        var database = Database.open(platform.dataFolder().resolve(DATABASE_FILE));
        return new HusbandryCore(platform.logger(), platform.backgroundExecutor(), database, CoreSettings.DEFAULT);
    }

    /** Finishes the studbook changes already asked for, then closes the database. */
    @Override
    public void close() {
        try {
            studbook.close();
        } finally {
            database.close();
        }
    }
}
